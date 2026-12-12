package com.kzjy.sophisticatedinterconnect.core;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** 只允许写入存储网络的物品栏包装，供次元卸货升级使用。 */
public class InsertOnlyHandler implements IItemHandler {
    private final StorageTarget target;
    private final Player player;

    public InsertOnlyHandler(StorageTarget target, Player player) {
        this.target = target;
        this.player = player;
    }

    public IItemHandler snapshot() {
        var stacks = target.contents(player);
        var view = new net.neoforged.neoforge.items.ItemStackHandler(stacks.size());
        for (int i = 0; i < stacks.size(); i++) {
            view.setStackInSlot(i, stacks.get(i));
        }
        return view;
    }

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return target.insert(stack, simulate, player);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }
}
