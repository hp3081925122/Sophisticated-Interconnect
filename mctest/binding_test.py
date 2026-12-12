# 次元升级 RS / AE2 / Tom's 绑定与写入测试。运行：MCTEST run mctest/binding_test.py
import json

PRE = """
var R = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries');
var RL = Java.loadClass('net.minecraft.resources.Identifier');
var Tx = Java.loadClass('net.neoforged.neoforge.transfer.transaction.Transaction');
var IRN = Java.loadClass('net.neoforged.neoforge.transfer.item.ItemResource');
var RK = Java.loadClass('net.minecraft.resources.ResourceKey');
var Regs = Java.loadClass('net.minecraft.core.registries.Registries');
function recipeKey(id){ return RK.create(Regs.RECIPE,RL.parse(id)); }
var IS = Java.loadClass('net.minecraft.world.item.ItemStack');
var BP = Java.loadClass('net.minecraft.core.BlockPos');
var Hand = Java.loadClass('net.minecraft.world.InteractionHand');
var BW = Java.loadClass('net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper');
var MDC = Java.loadClass('com.kzjy.sophisticatedinterconnect.registry.ModDataComponents');
function item(id, n) { return new IS(R.ITEM.getValue(RL.parse(id)), n || 1); }
function sp() { return server.getPlayerList().getPlayers().get(0); }
function bag() { return BW.fromStack(sp().getInventory().getItem(1)); }
function wrapper(n) {
    var entries=bag().getUpgradeHandler().getSlotWrappers().entrySet().iterator();
    while(entries.hasNext()){var e=entries.next(); if(Number(e.getKey())==n) return e.getValue();}
    throw 'missing upgrade '+n;
}
function lvl() { return server.overworld(); }
"""


def sjs(code):
    """在服务端线程执行，返回字符串结果。"""
    js(PRE + "var __r = null; server.execute(function(){ try { __r = String((function(){" + code
       + "})()); } catch (e) { __r = 'ERR ' + e; } });", reset=True)
    for _ in range(50):
        sleep(0.1)
        r = js("__r")
        if r is not None and r != "null":
            if str(r).startswith("ERR"):
                raise AssertionError(str(r))
            return r
    raise AssertionError("server js timeout")


def sneak(on):
    js("mc.options.keyShift.setDown(%s)" % ("true" if on else "false"))
    wait_until(lambda: sjs("return sp().isShiftKeyDown();") == str(on).lower(), timeout=4, desc="sneak sync")


def link(upgrade_id, x, y, z):
    command("clear @s")
    command("give @s %s" % upgrade_id)
    select(0)
    command("tp @s %s %s %s" % (x + 0.5, y, z - 2.5))
    look(at=(x + 0.5, y + 0.5, z + 0.5))
    sneak(True)
    use_block(x, y, z)
    sleep(0.5)
    sneak(False)
    return sjs("var g = sp().getMainHandItem().get(MDC.LINKED_NETWORK.get()); return g == null ? 'none' : g.pos().toShortString();")


def give_backpack_with_held_upgrade(fill=None):
    """把快捷栏 0 的升级装进快捷栏 1 的新背包，可选往背包里放物品。背包要先打开一次才会初始化槽位。"""
    sjs("var p = sp(); p.getInventory().setItem(1, item('sophisticatedbackpacks:diamond_backpack')); return 'ok';")
    select(1)
    look(0, -90)
    use_item()
    wait_screen("backpack", timeout=5)
    close()
    wait_closed()
    code = """
    var p = sp(); var up = p.getInventory().getItem(0).copy(); var bp = p.getInventory().getItem(1);
    var w = BW.fromStack(bp); w.getUpgradeHandler().setStackInSlot(0, up);
    %s
    p.getInventory().setItem(0, IS.EMPTY); return 'upgrade slots=' + w.getUpgradeHandler().size()
        + ' installed=' + w.getUpgradeHandler().getStackInSlot(0).getItem();
    """ % (("w.getInventoryHandler().setStackInSlot(0,item('%s', %d));" % fill) if fill else "")
    return sjs(code)


def count(code, item_id):
    return int(float(sjs(code % (Y, item_id))))


def outside(item_id):
    return sjs("""
    var id=R.ITEM.getValue(RL.parse('%s')), p=sp(), inv=p.getInventory();
    var bag=BW.fromStack(inv.getItem(1)).getInventoryHandler();
    var loose=0, stored=0, ground=0;
    for(var i=0;i<inv.getContainerSize();i++){
        var a=inv.getItem(i); if(a.getItem().equals(id)) loose+=a.getCount();
    }
    for(var i=0;i<bag.size();i++){
        var b=bag.getStackInSlot(i); if(b.getItem().equals(id)) stored+=b.getCount();
    }
    var drops=lvl().getEntitiesOfClass(Java.loadClass('net.minecraft.world.entity.item.ItemEntity'),p.getBoundingBox().inflate(8));
    for(var j=0;j<drops.size();j++){
        var s=drops.get(j).getItem(); if(s.getItem().equals(id)) ground+=s.getCount();
    }
    return loose+','+stored+','+ground;
    """ % item_id)


expect(str(js("String(server.getWorldData().getLevelName())")).startswith("sophisticatedinterconnect-regression"),
       "仅允许在专用回归测试存档运行")
if state().get("screen"):
    close()
    wait_closed()
mods = {"RS": "refinedstorage", "AE2": "ae2", "Toms": "toms_storage"}
active = [name for name, mod in mods.items() if sjs("return Java.loadClass('net.neoforged.fml.ModList').get().isLoaded('%s');" % mod) == "true"]
variant = str(js("String(server.getWorldData().getLevelName())")).removeprefix("sophisticatedinterconnect-regression")
expect(active == {"-rs": ["RS"], "-ae2": ["AE2"], "-toms": ["Toms"], "-none": [], "-2612": list(mods), "": list(mods)}[variant],
       "unexpected storage dependencies " + str(active))
print("active networks", active)
for name, suffix in (("RS", ""), ("AE2", "_ae2"), ("Toms", "_toms")):
    for upgrade in ("pickup", "deposit"):
        recipe = "sophisticatedinterconnect:dimensional_%s_upgrade%s" % (upgrade, suffix)
        present = sjs("return server.getRecipeManager().byKey(recipeKey('%s')).isPresent();" % recipe)
        expect((present == "true") == (name in active), "recipe availability " + recipe)

Y = 80
command("gamemode creative @s")
command("tp @s 20 80 0")
command("fill 12 79 -6 44 79 10 stone")
command("gamerule minecraft:spawn_mobs false")
command("fill 15 %d -2 40 %d 8 air" % (Y, Y + 3))
command("kill @e[type=item,distance=..32]")

if "RS" in active:
    # RS：创造控制器 + 1k 存储方块
    command("setblock 20 %d 2 refinedstorage:creative_controller" % Y)
    command("setblock 21 %d 2 refinedstorage:1k_storage_block" % Y)
if "AE2" in active:
    # AE2：创造能源元件 + 控制器 + 驱动器（插 1k 元件）
    command("setblock 25 %d 2 ae2:creative_energy_cell" % Y)
    command("setblock 26 %d 2 ae2:controller" % Y)
    command("setblock 27 %d 2 ae2:drive" % Y)
    print(sjs("lvl().getBlockEntity(new BP(27, %d, 2)).getInternalInventory().setItemDirect(0, item('ae2:item_storage_cell_1k')); return 'cell';" % Y))
if "Toms" in active:
    # Tom's：物品栏连接器 + 箱子
    command("setblock 32 %d 2 toms_storage:inventory_connector" % Y)
    command("setblock 33 %d 2 minecraft:chest" % Y)
sleep(3)

RS_COUNT = """
var be = lvl().getBlockEntity(new BP(20, %d, 2)); var n = be.getNetworkForItem();
var S = Java.loadClass('com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent');
var IR = Java.loadClass('com.refinedmods.refinedstorage.common.support.resource.ItemResource');
return n.getComponent(S).get(IR.ofItemStack(item('%s'))) ;
"""
AE_COUNT = """
var G = Java.loadClass('appeng.api.networking.GridHelper'); var K = Java.loadClass('appeng.api.stacks.AEItemKey');
var D = Java.loadClass('net.minecraft.core.Direction');
var node = G.getNodeHost(lvl(), new BP(26, %d, 2)).getGridNode(D.UP);
return node.getGrid().getStorageService().getInventory().getAvailableStacks().get(K.of(item('%s')));
"""
TOMS_COUNT = """
var be = lvl().getBlockEntity(new BP(33, %d, 2)); var c = 0;
for (var i = 0; i < be.getContainerSize(); i++) { var s = be.getItem(i); if (s.getItem().equals(R.ITEM.getValue(RL.parse('%s')))) c += s.getCount(); }
return c;
"""

targets = [
    ("RS", 20, RS_COUNT),
    ("AE2", 26, AE_COUNT),
    ("Toms", 32, TOMS_COUNT),
]
results = {}

for name, x, count_code in targets:
    if name not in active:
        continue
    # 1) 绑定
    linked = link("sophisticatedinterconnect:dimensional_pickup_upgrade", x, Y, 2)
    print(name, "linked ->", linked)
    results[name + " link"] = linked
    expect(linked.startswith("%d, %d, 2" % (x, Y)), "%s link failed: %s" % (name, linked))

    inherited = sjs("""
    var up=sp().getMainHandItem();
    var items=new (Java.loadClass('java.util.ArrayList'))();
    for(var i=0;i<9;i++) items.add(i==4?up.copy():item(i==3||i==5?'minecraft:gold_ingot':'minecraft:popped_chorus_fruit'));
    var input=Java.loadClass('net.minecraft.world.item.crafting.CraftingInput').of(3,3,items);
    var recipe=server.getRecipeManager().byKey(recipeKey('sophisticatedinterconnect:dimensional_magnet_upgrade')).get().value();
    var out=recipe.assemble(input);
    return recipe.matches(input,lvl()) && up.get(MDC.ENDPOINT.get()).equals(out.get(MDC.ENDPOINT.get()))
        && up.get(MDC.LINKED_NETWORK.get()).equals(out.get(MDC.LINKED_NETWORK.get()));
    """)
    expect(inherited == "true", name + " recipe lost endpoint")
    # 从下界解析主世界已加载的绑定点，模拟写入不能改变库存
    simulated = sjs("""
    var links=Java.loadClass('com.kzjy.sophisticatedinterconnect.core.StorageLinks');
    var nether=server.getLevel(Java.loadClass('net.minecraft.world.level.Level').NETHER);
    var target=links.resolve(nether, sp().getMainHandItem(), sp());
    var probe=Tx.openRoot();
    try { return target!=null && target.insert(IRN.of(item('minecraft:diamond')),5,probe,sp(),function(left){})==5; }
    finally { probe.close(); }
    """)
    expect(simulated == "true" and count(count_code, "minecraft:diamond") == 0, name + " cross dimension simulation")
    # 2) 拾取：掉落物应进入网络，不进背包
    print(give_backpack_with_held_upgrade())
    before = sjs(count_code % (Y, "minecraft:diamond"))
    expect(not before.startswith("ERR"), "%s count query failed: %s" % (name, before))
    command("tp @s %s %s %s" % (x + 0.5, Y, -1.5))
    command("summon item %s %s %s {Item:{id:'minecraft:diamond',count:5},PickupDelay:0}" % (x + 0.5, Y, -1.5))
    wait_until(lambda: sjs(count_code % (Y, "minecraft:diamond")) not in (before,), timeout=5, desc=name + " pickup")
    after = sjs(count_code % (Y, "minecraft:diamond"))
    inv = sjs("var c=0; var inv=sp().getInventory(); for (var i=0;i<inv.getContainerSize();i++){ if(inv.getItem(i).getItem().equals(R.ITEM.getValue(RL.parse('minecraft:diamond')))) c+=inv.getItem(i).getCount(); } return c;")
    print(name, "pickup diamonds network:", before, "->", after, "player inv:", inv)
    expect(float(after) - float(before) == 5 and outside("minecraft:diamond") == "0,0,0",
           name + " pickup count mismatch")
    results[name + " pickup"] = "%s -> %s, inv %s" % (before, after, inv)

    # 3) 卸货：背包里的 3 个绿宝石潜行右键卸入网络
    command("clear @s")
    command("give @s sophisticatedinterconnect:dimensional_deposit_upgrade")
    select(0)
    print(give_backpack_with_held_upgrade(("minecraft:emerald", 3)))
    select(1)
    e_before = sjs(count_code % (Y, "minecraft:emerald"))
    command("tp @s %s %s %s" % (x + 0.5, Y, -0.5))
    look(at=(x + 0.5, Y + 0.5, 2.5))
    sneak(True)
    use_block(x, Y, 2)
    sleep(0.5)
    sneak(False)
    sleep(0.5)
    e_after = sjs(count_code % (Y, "minecraft:emerald"))
    placed = sjs("return lvl().getBlockState(new BP(%d, %d, 1)).getBlock().toString();" % (x, Y))
    print(name, "deposit emeralds network:", e_before, "->", e_after, "block in front:", placed)
    expect(float(e_after) - float(e_before) == 3 and outside("minecraft:emerald") == "0,0,0",
           name + " deposit count mismatch")
    results[name + " deposit"] = "%s -> %s" % (e_before, e_after)

    # 同一个背包切换三种过滤模式，检查允许与拒绝两侧
    for mode in ("INVENTORY", "ALLOW", "BLOCK"):
        sjs("""
        var type=Java.loadClass('net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositFilterType');
        var f=wrapper(0).getFilterLogic();
        f.setDepositFilterType(type.valueOf('%s'));
        if('%s' != 'INVENTORY') f.getFilterHandler().setStackInSlot(0,item('%s'));
        var inv=bag().getInventoryHandler();
        inv.setStackInSlot(0,item('minecraft:diamond',2));
        inv.setStackInSlot(1,item('minecraft:coal',4));
        return 'ok';
        """ % (mode, mode, "minecraft:coal" if mode == "BLOCK" else "minecraft:diamond"))
        start = count(count_code, "minecraft:diamond")
        sneak(True)
        use_block(x, Y, 2)
        sneak(False)
        wait_until(lambda: count(count_code, "minecraft:diamond") == start + 2, timeout=4, desc=name + " " + mode)
        expect(outside("minecraft:coal") == "0,4,0" and count(count_code, "minecraft:coal") == 0
               and outside("minecraft:diamond") == "0,0,0", name + " filter " + mode)
        print(name, "filter", mode, "2 diamonds accepted, 4 coal retained")

    linked = link("sophisticatedinterconnect:dimensional_magnet_upgrade", x, Y, 2)
    expect(linked == "%d, %d, 2" % (x, Y), name + " magnet binding failed")
    print(give_backpack_with_held_upgrade())
    initial = count(count_code, "minecraft:iron_ingot")
    command("summon item %s 80 -0.5 {Item:{id:'minecraft:iron_ingot',count:7},PickupDelay:0}" % (x + 3.5))
    wait_until(lambda: count(count_code, "minecraft:iron_ingot") == initial + 7, timeout=8, desc=name + " magnet")
    expect(outside("minecraft:iron_ingot") == "0,0,0", name + " magnet duplicate")
    results[name + " magnet"] = 7

if "Toms" in active:
    # 合并经验球，单次灌入限制可能让剩余经验被玩家吸收
    sjs("""
    bag().getUpgradeHandler().setStackInSlot(1,item('sophisticatedbackpacks:tank_upgrade'));
    wrapper(0).setPickupXp(true);
    return bag().getFluidHandler().get().size();
    """)
    base_xp = int(sjs("return sp().totalExperience;"))
    command("summon experience_orb 37 80 4 {Value:7s,Count:10}")
    fluid = "return bag().getFluidHandler().get().getAmountAsInt(0);"
    wait_until(lambda: int(sjs(fluid)) > 0 and int(sjs(fluid)) + 20 * (int(sjs("return sp().totalExperience;")) - base_xp) == 1400,
               timeout=8, desc="merged xp conservation")
    print("xp merged", sjs(fluid), "player", int(sjs("return sp().totalExperience;")) - base_xp)

    # 仅余 30 毫桶时只允许写入 1 点，剩余 6 点由玩家回收
    top = sjs("""
    var h=bag().getFluidHandler().get();
    var F=Java.loadClass('net.p3pp3rf1y.sophisticatedcore.init.ModFluids');
    var goal=h.getCapacityAsLong(0,h.getResource(0))-30;
    for(var n=0;n<100 && h.getAmountAsInt(0)<goal;n++){
        var tx=Tx.openRoot();
        try { h.insert(F.EXPERIENCE_TAG,goal-h.getAmountAsInt(0),F.XP_STILL.get(),tx); tx.commit(); }
        finally { tx.close(); }
    }
    if(h.getAmountAsInt(0)!=goal) throw 'tank setup';
    return goal;
    """)
    base_xp = int(sjs("return sp().totalExperience;"))
    command("summon experience_orb 37 80 4 {Value:7s,Count:1}")
    wait_until(lambda: int(sjs(fluid)) == int(top) + 20, timeout=5, desc="xp whole point")
    command("tp @s 37 80 4")
    wait_until(lambda: int(sjs("return sp().totalExperience;")) == base_xp + 6, timeout=6, desc="xp remainder")
    print("xp limited 20 mB, 6 xp retained")

    # 同时安装关闭吸物的磁吸和已绑定拾取
    linked = link("sophisticatedinterconnect:dimensional_pickup_upgrade", 32, Y, 2)
    print(give_backpack_with_held_upgrade())
    sjs("""
    bag().getUpgradeHandler().setStackInSlot(1,item('sophisticatedinterconnect:dimensional_magnet_upgrade'));
    wrapper(1).setPickupItems(false);
    return 'ok';
    """)
    command("summon item 32.5 80 -0.5 {Item:{id:'minecraft:gold_ingot',count:6},PickupDelay:0}")
    wait_until(lambda: count(TOMS_COUNT, "minecraft:gold_ingot") == 6, timeout=5, desc="coexist pickup")
    expect(outside("minecraft:gold_ingot") == "0,0,0", "coexist duplicate")
    print("coexist pickup 6")

    # 将未绑定的磁吸放在拾取前，验证拾取优先级
    sjs("""
    var h=bag().getUpgradeHandler(), pickup=h.getStackInSlot(0).copy();
    h.setStackInSlot(1,IS.EMPTY);
    h.setStackInSlot(0,item('sophisticatedinterconnect:dimensional_magnet_upgrade'));
    h.setStackInSlot(1,pickup);
    return 'ok';
    """)
    command("summon item 32.5 80 -0.5 {Item:{id:'minecraft:gold_ingot',count:2},PickupDelay:0}")
    wait_until(lambda: count(TOMS_COUNT, "minecraft:gold_ingot") == 8, timeout=5, desc="reverse pickup order")
    expect(outside("minecraft:gold_ingot") == "0,0,0", "reverse duplicate")
    sjs("wrapper(0).setPickupItems(false); return 'ok';")

    # 仅剩两个空位，网络接收两个，其余三个回退背包
    sjs("""
    var chest=lvl().getBlockEntity(new BP(33,80,2));
    for(var i=0;i<chest.getContainerSize();i++) chest.setItem(i,item('minecraft:stone',64));
    chest.setItem(0,item('minecraft:copper_ingot',62));
    return 'ok';
    """)
    sleep(1)
    command("summon item 32.5 80 -0.5 {Item:{id:'minecraft:copper_ingot',count:5},PickupDelay:0}")
    wait_until(lambda: outside("minecraft:copper_ingot") == "0,3,0", timeout=5, desc="partial fallback")
    expect(count(TOMS_COUNT, "minecraft:copper_ingot") == 64, "partial count mismatch")
    print("fallback network 2, bag 3")
    command("summon item 32.5 80 -0.5 {Item:{id:'minecraft:carrot',count:8},PickupDelay:0}")
    wait_until(lambda: outside("minecraft:carrot") == "0,8,0", timeout=5, desc="full fallback")
    expect(count(TOMS_COUNT, "minecraft:carrot") == 0, "full network received carrots")
    command("setblock 32 80 2 air")
    command("summon item 32.5 80 -0.5 {Item:{id:'minecraft:apple',count:4},PickupDelay:0}")
    wait_until(lambda: outside("minecraft:apple") == "0,4,0", timeout=5, desc="offline fallback")
    command("setblock 33 80 2 air")
    command("setblock 33 80 2 minecraft:chest")
    command("setblock 32 80 2 toms_storage:inventory_connector")
    sleep(2)
    command("summon item 32.5 80 -0.5 {Item:{id:'minecraft:bread',count:6},PickupDelay:0}")
    wait_until(lambda: outside("minecraft:bread") == "0,6,0", timeout=5, desc="replacement fallback")
    expect(count(TOMS_COUNT, "minecraft:bread") == 0, "replacement received items")
    print("guard offline 4, replaced endpoint 6 retained")
if "RS" in active and "AE2" in active:
    # 在活动的 RS 控制器旁点击没有网络的 AE2 装饰方块
    command("setblock 19 80 2 ae2:quartz_block")
    command("clear @s")
    command("give @s sophisticatedinterconnect:dimensional_deposit_upgrade")
    select(0)
    print(give_backpack_with_held_upgrade(("minecraft:amethyst_shard", 9)))
    command("tp @s 19.5 80 -0.5")
    look(at=(19.5,80.5,2.5))
    sneak(True)
    use_block(19,80,2)
    sneak(False)
    expect(count(RS_COUNT,"minecraft:amethyst_shard") == 0 and outside("minecraft:amethyst_shard") == "0,9,0",
           "incorrect adjacent deposit")
    print("guard adjacent deposit 9 retained")

if not active:
    command("clear @s")
    command("give @s sophisticatedinterconnect:dimensional_pickup_upgrade")
    select(0)
    print(give_backpack_with_held_upgrade())
    command("summon item 20 80 0 {Item:{id:'minecraft:diamond',count:5},PickupDelay:0}")
    wait_until(lambda: outside("minecraft:diamond") == "0,5,0", timeout=5, desc="no optional dependencies")
    print("fallback no networks 5 retained")

print(json.dumps(results, ensure_ascii=False, indent=1))
screenshot("setup")
assert_no_errors()
