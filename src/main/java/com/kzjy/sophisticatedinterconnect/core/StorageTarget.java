package com.kzjy.sophisticatedinterconnect.core;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/** 升级可以写入物品的存储目标（RS 网络、AE2 网络或物品栏方块）。 */
public interface StorageTarget {
    boolean isActive();

    default boolean canInsert(@Nullable Player player) {
        return isActive();
    }

    /** 只在卸货按目标库存过滤时读取物品种类。 */
    default java.util.List<ItemStack> contents(Player player) {
        return java.util.List.of();
    }

    int insert(ItemResource resource, int amount, TransactionContext tx,
               @Nullable Player player, Consumer<ItemStack> recover);
}
