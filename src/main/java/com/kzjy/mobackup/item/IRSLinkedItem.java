package com.kzjy.mobackup.item;

import com.kzjy.mobackup.core.StorageLinks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/** 潜行右键 RS、AE2 网络方块或 Tom's 物品栏连接器完成绑定。 */
public interface IRSLinkedItem {
    default InteractionResult handleUseOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        Level level = ctx.getLevel();
        if (player == null || !StorageLinks.isLinkable(level.getBlockState(ctx.getClickedPos()))) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            if (StorageLinks.at(serverLevel, ctx.getClickedPos()) != null) {
                StorageLinks.link(player.getItemInHand(ctx.getHand()), GlobalPos.of(level.dimension(), ctx.getClickedPos()));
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
