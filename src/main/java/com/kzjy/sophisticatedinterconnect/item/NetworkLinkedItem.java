package com.kzjy.sophisticatedinterconnect.item;

import com.kzjy.sophisticatedinterconnect.core.StorageLinks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import java.util.List;

/** 潜行右键 RS、AE2 网络方块或 Tom's 物品栏连接器完成绑定。 */
public interface NetworkLinkedItem {
    /** 部分方块（如 Tom's 物品栏连接器）潜行右键时也会自己处理交互，因此在事件里优先绑定。 */
    static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getUseBlock() == net.minecraftforge.eventbus.api.Event.Result.DENY
                || event.getUseItem() == net.minecraftforge.eventbus.api.Event.Result.DENY || event.getEntity().isSpectator()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!event.getEntity().isShiftKeyDown() || !(stack.getItem() instanceof NetworkLinkedItem)) {
            return;
        }
        InteractionResult result = tryLink(event.getEntity(), event.getLevel(), event.getPos(), stack);
        if (result != InteractionResult.PASS) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    private static InteractionResult tryLink(Player player, Level level, BlockPos pos, ItemStack stack) {
        if (!StorageLinks.isLinkable(level.getBlockState(pos))) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            if (StorageLinks.link(stack, serverLevel, pos, player)) {
                player.displayClientMessage(Component.translatable("misc.sophisticatedinterconnect.link.linked"), true);
            } else {
                player.displayClientMessage(Component.translatable("misc.sophisticatedinterconnect.link.not_found"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    default void appendLinkTooltip(ItemStack stack, List<Component> tooltip) {
        GlobalPos link = StorageLinks.getLink(stack);
        if (link != null && StorageLinks.endpoint(stack) != null) {
            tooltip.add(Component.translatable("misc.sophisticatedinterconnect.link.tooltip",
                    link.pos().getX(), link.pos().getY(), link.pos().getZ(),
                    link.dimension().location().toString()).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("misc.sophisticatedinterconnect.link.unlinked").withStyle(ChatFormatting.RED));
        }
    }
}
