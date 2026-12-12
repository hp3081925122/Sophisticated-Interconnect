package com.kzjy.mobackup.core;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/** 升级可以写入物品的存储目标（RS 网络、AE2 网络或物品栏方块）。 */
public interface StorageTarget {
    boolean isActive();

    /** 写入物品，返回未写入的剩余部分。 */
    ItemStack insert(ItemStack stack, boolean simulate, @Nullable Player player);
}
