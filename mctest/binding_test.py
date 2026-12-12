# 次元升级 RS / AE2 / Tom's 绑定与写入测试。运行：MCTEST run mctest/binding_test.py
import json

PRE = """
var R = Java.loadClass('net.minecraft.core.registries.BuiltInRegistries');
var RL = Java.loadClass('net.minecraft.resources.ResourceLocation');
var IS = Java.loadClass('net.minecraft.world.item.ItemStack');
var BP = Java.loadClass('net.minecraft.core.BlockPos');
var Hand = Java.loadClass('net.minecraft.world.InteractionHand');
var BW = Java.loadClass('net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper');
var MDC = Java.loadClass('com.kzjy.mobackup.registry.ModDataComponents');
function item(id, n) { return new IS(R.ITEM.get(RL.parse(id)), n || 1); }
function sp() { return server.getPlayerList().getPlayers().get(0); }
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
            return r
    raise AssertionError("server js timeout")


def sneak(on):
    js("mc.options.keyShift.setDown(%s)" % ("true" if on else "false"))
    frames(5)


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
    sjs("var p = sp(); p.getInventory().setItem(1, item('sophisticatedbackpacks:backpack')); return 'ok';")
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
    p.getInventory().setItem(0, IS.EMPTY); return 'upgrade slots=' + w.getUpgradeHandler().getSlots()
        + ' installed=' + w.getUpgradeHandler().getStackInSlot(0).getItem();
    """ % (("w.getInventoryHandler().insertItem(item('%s', %d), false);" % fill) if fill else "")
    return sjs(code)


p = player()
Y = int(p["y"])
command("gamerule doMobSpawning false")
command("fill 15 %d -2 40 %d 8 air" % (Y, Y + 3))

# RS：创造控制器 + 1k 存储方块
command("setblock 20 %d 2 refinedstorage:creative_controller" % Y)
command("setblock 21 %d 2 refinedstorage:1k_storage_block" % Y)
# AE2：创造能源元件 + 控制器 + 驱动器（插 1k 元件）
command("setblock 25 %d 2 ae2:creative_energy_cell" % Y)
command("setblock 26 %d 2 ae2:controller" % Y)
command("setblock 27 %d 2 ae2:drive" % Y)
print(sjs("lvl().getBlockEntity(new BP(27, %d, 2)).getInternalInventory().setItemDirect(0, item('ae2:item_storage_cell_1k')); return 'cell';" % Y))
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
for (var i = 0; i < be.getContainerSize(); i++) { var s = be.getItem(i); if (s.is(R.ITEM.get(RL.parse('%s')))) c += s.getCount(); }
return c;
"""

targets = [
    ("RS", 20, RS_COUNT),
    ("AE2", 26, AE_COUNT),
    ("Toms", 32, TOMS_COUNT),
]
results = {}

for name, x, count_code in targets:
    # 1) 绑定
    linked = link("mobackup:dimensional_pickup_upgrade", x, Y, 2)
    print(name, "linked ->", linked)
    results[name + " link"] = linked
    expect(linked.startswith("%d, %d, 2" % (x, Y)), "%s link failed: %s" % (name, linked))

    # 2) 拾取：掉落物应进入网络，不进背包
    print(give_backpack_with_held_upgrade())
    before = sjs(count_code % (Y, "minecraft:diamond"))
    expect(not before.startswith("ERR"), "%s count query failed: %s" % (name, before))
    command("tp @s %s %s %s" % (x + 0.5, Y, -1.5))
    command("summon item %s %s %s {Item:{id:'minecraft:diamond',count:5},PickupDelay:0}" % (x + 0.5, Y, -1.5))
    wait_until(lambda: sjs(count_code % (Y, "minecraft:diamond")) not in (before,), timeout=5, desc=name + " pickup")
    after = sjs(count_code % (Y, "minecraft:diamond"))
    inv = sjs("var c=0; var inv=sp().getInventory(); for (var i=0;i<inv.getContainerSize();i++){ if(inv.getItem(i).is(R.ITEM.get(RL.parse('minecraft:diamond')))) c+=inv.getItem(i).getCount(); } return c;")
    print(name, "pickup diamonds network:", before, "->", after, "player inv:", inv)
    results[name + " pickup"] = "%s -> %s, inv %s" % (before, after, inv)

    # 3) 卸货：背包里的 3 个绿宝石潜行右键卸入网络
    command("clear @s")
    command("give @s mobackup:dimensional_deposit_upgrade")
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
    results[name + " deposit"] = "%s -> %s" % (e_before, e_after)

print(json.dumps(results, ensure_ascii=False, indent=1))
screenshot("setup")
assert_no_errors()
