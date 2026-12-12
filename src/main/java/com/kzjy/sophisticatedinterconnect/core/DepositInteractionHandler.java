package com.kzjy.sophisticatedinterconnect.core;

import com.kzjy.sophisticatedinterconnect.wrapper.DimensionalDepositUpgradeWrapper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.p3pp3rf1y.sophisticatedbackpacks.api.IItemHandlerInteractionUpgrade;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.api.CapabilityBackpackWrapper;

import java.util.List;
import java.util.Set;

/**
 * 手持装有次元卸货升级的背包潜行右键 RS 或 AE2 方块时，把背包物品写入整个网络。
 * Tom's 物品栏连接器本身暴露物品栏，由精妙背包原有的卸货逻辑处理。
 */
public final class DepositInteractionHandler {
    private static final Set<String> NETWORK_NAMESPACES = Set.of("refinedstorage", "ae2");

    private DepositInteractionHandler() {
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getUseBlock() == net.minecraftforge.eventbus.api.Event.Result.DENY
                || event.getUseItem() == net.minecraftforge.eventbus.api.Event.Result.DENY || event.getEntity().isSpectator()) {
            return;
        }
        Player player = event.getEntity();
        if (!player.isShiftKeyDown() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ItemStack stack = player.getItemInHand(event.getHand());
        if (!(stack.getItem() instanceof BackpackItem)) {
            return;
        }
        BlockPos pos = event.getPos();
        if (!NETWORK_NAMESPACES.contains(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getNamespace())) {
            return;
        }
        var backpack = stack.getCapability(CapabilityBackpackWrapper.getCapabilityInstance()).resolve();
        if (backpack.isEmpty()) {
            return;
        }
        List<DimensionalDepositUpgradeWrapper> upgrades = backpack.get().getUpgradeHandler()
                .getWrappersThatImplement(IItemHandlerInteractionUpgrade.class).stream()
                .filter(DimensionalDepositUpgradeWrapper.class::isInstance)
                .map(DimensionalDepositUpgradeWrapper.class::cast)
                .toList();
        if (upgrades.isEmpty()) {
            return;
        }

        StorageTarget target = level.mayInteract(player, pos) ? StorageLinks.at(level, pos) : null;
        if (target != null && target.canInsert(player)) {
            InsertOnlyHandler handler = new InsertOnlyHandler(target, player);
            upgrades.forEach(u -> u.onHandlerInteract(handler, player));
        } else {
            player.displayClientMessage(Component.translatable("misc.sophisticatedinterconnect.link.not_found"), true);
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
