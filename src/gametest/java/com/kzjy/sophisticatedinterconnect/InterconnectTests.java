package com.kzjy.sophisticatedinterconnect;

import com.kzjy.sophisticatedinterconnect.core.InsertOnlyHandler;
import com.kzjy.sophisticatedinterconnect.core.StorageLinks;
import com.kzjy.sophisticatedinterconnect.registry.ModItems;
import com.kzjy.sophisticatedinterconnect.wrapper.DimensionalDepositUpgradeWrapper;
import com.kzjy.sophisticatedinterconnect.wrapper.DimensionalMagnetUpgradeWrapper;
import com.kzjy.sophisticatedinterconnect.wrapper.DimensionalPickupUpgradeWrapper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedbackpacks.api.CapabilityBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import java.util.UUID;

@GameTestHolder(SophisticatedInterconnect.MOD_ID)
@PrefixGameTestTemplate(false)
public final class InterconnectTests {
    private static final String EMPTY = "bastion/treasure/extensions/empty";

    private static IBackpackWrapper backpack() {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("sophisticatedbackpacks:diamond_backpack")));
        var bag = stack.getCapability(CapabilityBackpackWrapper.getCapabilityInstance()).resolve().orElseThrow();
        bag.setSlotNumbers(81, 3);
        bag.setContentsUuid(UUID.randomUUID());
        return bag;
    }

    @GameTest(templateNamespace = "minecraft", template = EMPTY)
    public static void offlineFallback(GameTestHelper test) {
        var bag = backpack();
        var pickup = new DimensionalPickupUpgradeWrapper(bag, new ItemStack(ModItems.DIMENSIONAL_PICKUP_UPGRADE.get()), s -> {});
        var magnet = new DimensionalMagnetUpgradeWrapper(bag, new ItemStack(ModItems.DIMENSIONAL_MAGNET_UPGRADE.get()), s -> {});
        ItemStack diamonds = new ItemStack(Items.DIAMOND, 5);
        test.assertTrue(pickup.pickup(test.getLevel(), diamonds.copy(), true).isEmpty(), "拾取模拟失败");
        test.assertTrue(bag.getInventoryHandler().getStackInSlot(0).isEmpty(), "模拟写入修改了背包");
        test.assertTrue(pickup.pickup(test.getLevel(), diamonds.copy(), false).isEmpty(), "离线拾取失败");
        test.assertTrue(magnet.pickup(test.getLevel(), diamonds.copy(), false).isEmpty(), "离线磁吸失败");
        test.assertTrue(bag.getInventoryHandler().getStackInSlot(0).getCount() == 10, "回退数量不守恒");
        test.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = EMPTY)
    public static void invalidTarget(GameTestHelper test) {
        var pos = new BlockPos(1, 1, 1);
        test.setBlock(pos, Blocks.CHEST);
        var upgrade = new ItemStack(ModItems.DIMENSIONAL_MAGNET_UPGRADE.get());
        test.assertFalse(StorageLinks.link(upgrade, test.getLevel(), test.absolutePos(pos),
                FakePlayerFactory.getMinecraft(test.getLevel())), "普通箱子被误绑定");
        test.assertTrue(StorageLinks.getLink(upgrade) == null, "失败后残留绑定");
        test.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = EMPTY, timeoutTicks = 180)
    public static void networkDeposit(GameTestHelper test) {
        var pos = new BlockPos(1, 1, 1);
        var level = test.getLevel();
        var player = FakePlayerFactory.getMinecraft(level);
        test.setBlock(pos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("refinedstorage:creative_controller")));
        test.setBlock(pos.east(), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("refinedstorage:1k_storage_block")));
        test.runAfterDelay(50, () -> {
            var upgrade = new ItemStack(ModItems.DIMENSIONAL_PICKUP_UPGRADE.get());
            var absolute = test.absolutePos(pos);
            test.assertTrue(StorageLinks.link(upgrade, level, absolute, player), "控制器绑定失败");
            var target = StorageLinks.resolve(level, upgrade, player);
            test.assertTrue(target != null && target.canInsert(player), "没有插入权限");
            var bag = backpack();
            bag.getInventoryHandler().setStackInSlot(0, new ItemStack(Items.EMERALD, 3));
            var deposit = new DimensionalDepositUpgradeWrapper(bag,
                    new ItemStack(ModItems.DIMENSIONAL_DEPOSIT_UPGRADE.get()), s -> {});
            deposit.onHandlerInteract(new InsertOnlyHandler(target, player), player);
            test.assertTrue(bag.getInventoryHandler().getStackInSlot(0).isEmpty(), "卸货后背包仍有残留");
            var network = com.refinedmods.refinedstorage.apiimpl.API.instance().getNetworkManager(level).getNetwork(absolute);
            test.assertTrue(network.getItemStorageCache().getList().getCount(new ItemStack(Items.EMERALD)) == 3, "网络数量错误");
            test.setBlock(pos, Blocks.AIR);
            test.assertTrue(StorageLinks.resolve(level, upgrade, player) == null, "拆除后仍能写入旧目标");
            test.succeed();
        });
    }

    @GameTest(templateNamespace = "minecraft", template = EMPTY, timeoutTicks = 180)
    public static void aeMagnet(GameTestHelper test) {
        var level = test.getLevel();
        var controller = new BlockPos(1, 1, 1);
        test.setBlock(controller, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:controller")));
        test.setBlock(new BlockPos(0, 1, 1), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:creative_energy_cell")));
        var drivePos = controller.east();
        test.setBlock(drivePos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:drive")));
        var drive = (appeng.blockentity.storage.DriveBlockEntity) level.getBlockEntity(test.absolutePos(drivePos));
        test.runAfterDelay(10, () -> drive.getInternalInventory().setItemDirect(0,
                new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:item_storage_cell_1k")))));
        test.runAfterDelay(65, () -> {
            var pos = test.absolutePos(controller);
            var upgrade = new ItemStack(ModItems.DIMENSIONAL_MAGNET_UPGRADE.get());
            var player = FakePlayerFactory.getMinecraft(level);
            test.assertTrue(StorageLinks.link(upgrade, level, pos, player), "无法绑定 ME 控制器");
            var bag = backpack();
            var magnet = new DimensionalMagnetUpgradeWrapper(bag, upgrade, s -> {});
            var iron = new ItemStack(Items.IRON_INGOT, 7);
            var target = StorageLinks.resolve(level, upgrade, null);
            var driveNode = appeng.api.networking.GridHelper.getNodeHost(level, test.absolutePos(drivePos)).getGridNode(net.minecraft.core.Direction.WEST);
            var controllerNode = appeng.api.networking.GridHelper.getNodeHost(level, pos).getGridNode(net.minecraft.core.Direction.EAST);
            test.assertTrue(target != null && target.isActive(), "控制器无法重新解析");
            test.assertTrue(driveNode.isActive() && driveNode.getGrid() == controllerNode.getGrid(), "驱动器未连接");
            test.assertTrue(drive.getCellInventory(0) != null, "存储元件未挂载");
            test.assertTrue(target.insert(iron.copy(), true, null).isEmpty(), "网络模拟未接收铁锭");
            var entity = new net.minecraft.world.entity.item.ItemEntity(level,
                    pos.getX() + 0.5, pos.getY() + 2, pos.getZ() + 0.5, iron.copy());
            entity.setNoPickUpDelay();
            level.addFreshEntity(entity);
            magnet.tick(null, level, pos);
            test.assertFalse(entity.isAlive(), "吸入后仍有掉落物");
            test.assertTrue(bag.getInventoryHandler().getStackInSlot(0).isEmpty(), "背包残留 " + bag.getInventoryHandler().getStackInSlot(0));
            var node = appeng.api.networking.GridHelper.getNodeHost(level, pos).getGridNode(net.minecraft.core.Direction.EAST);
            long amount = node.getGrid().getStorageService().getInventory().getAvailableStacks()
                    .get(appeng.api.stacks.AEItemKey.of(iron));
            test.assertTrue(amount == 7, "ME 存储数量错误");
            test.succeed();
        });
    }

    @GameTest(templateNamespace = "minecraft", template = EMPTY)
    public static void mergedExperience(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 1, 1));
        var bag = backpack();
        bag.getUpgradeHandler().setStackInSlot(0, new ItemStack(ModItems.DIMENSIONAL_MAGNET_UPGRADE.get()));
        bag.getUpgradeHandler().setStackInSlot(1, new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.parse("sophisticatedbackpacks:tank_upgrade"))));
        var magnet = (DimensionalMagnetUpgradeWrapper) bag.getUpgradeHandler().getSlotWrappers().get(0);
        magnet.setPickupXp(true);
        var orb = new net.minecraft.world.entity.ExperienceOrb(level, pos.getX(), pos.getY(), pos.getZ(), 7);
        orb.count = 10;
        level.addFreshEntity(orb);
        magnet.tick(null, level, pos);
        var tank = bag.getFluidHandler().orElseThrow();
        test.runAfterDelay(12, () -> {
            magnet.tick(null, level, pos);
            int stored = tank.getFluidInTank(0).getAmount();
            test.assertTrue(stored == 1400, "合并经验球转换后应为 1400 毫桶，实际为 " + stored);
            test.succeed();
        });
    }
}
