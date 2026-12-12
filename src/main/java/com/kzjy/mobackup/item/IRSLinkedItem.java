package com.kzjy.mobackup.item;

import com.kzjy.mobackup.core.StorageLinks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.List;

/** 潜行右键 RS、AE2 网络方块或 Tom's 物品栏连接器完成绑定。 */
public interface IRSLinkedItem {
    default InteractionResult handleUseOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        return player == null ? InteractionResult.PASS
                : tryLink(player, ctx.getLevel(), ctx.getClickedPos(), player.getItemInHand(ctx.getHand()));
    }

    /** 部分方块（如 Tom's 物品栏连接器）潜行右键时也会自己处理交互，因此在事件里优先绑定。 */
    static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!event.getEntity().isShiftKeyDown() || !(stack.getItem() instanceof IRSLinkedItem)) {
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
            if (StorageLinks.at(serverLevel, pos) != null) {
                StorageLinks.link(stack, GlobalPos.of(level.dimension(), pos));
                player.displayClientMessage(Component.translatable("misc.mobackup.link.linked"), true);
            } else {
                player.displayClientMessage(Component.translatable("misc.mobackup.link.not_found"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    default void appendLinkTooltip(ItemStack stack, List<Component> tooltip) {
        GlobalPos link = StorageLinks.getLink(stack);
        if (link != null) {
            tooltip.add(Component.translatable("misc.mobackup.link.tooltip",
                    link.pos().getX(), link.pos().getY(), link.pos().getZ(),
                    link.dimension().location().toString()).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("misc.mobackup.link.unlinked").withStyle(ChatFormatting.RED));
        }
    }
}
