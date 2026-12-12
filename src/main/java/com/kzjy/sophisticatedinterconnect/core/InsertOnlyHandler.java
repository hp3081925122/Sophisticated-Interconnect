package com.kzjy.sophisticatedinterconnect.core;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.neoforged.neoforge.transfer.ResourceHandler;
import java.util.List;

/** 只允许写入存储网络的物品栏包装，供次元卸货升级使用。 */
public class InsertOnlyHandler implements ResourceHandler<ItemResource> {
    private final StorageTarget target;
    private final Player player;

    public InsertOnlyHandler(StorageTarget target, Player player) {
        this.target = target;
        this.player = player;
    }

    private List<ItemStack> contents = List.of();

    public void snapshot() {
        contents = target.contents(player);
    }

    @Override
    public int size() {
        return Math.max(1, contents.size());
    }

    @Override
    public ItemResource getResource(int slot) {
        return contents.isEmpty() ? ItemResource.EMPTY : ItemResource.of(contents.get(slot));
    }

    @Override
    public long getAmountAsLong(int slot) {
        return contents.isEmpty() ? 0 : contents.get(slot).getCount();
    }

    @Override
    public long getCapacityAsLong(int slot, ItemResource resource) {
        return Integer.MAX_VALUE;
    }

    @Override
    public boolean isValid(int slot, ItemResource resource) {
        return true;
    }

    @Override
    public int insert(int slot, ItemResource resource, int amount, TransactionContext tx) {
        return target.insert(resource, amount, tx, player, player.getInventory()::placeItemBackInInventory);
    }

    @Override
    public int extract(int slot, ItemResource resource, int amount, TransactionContext tx) {
        return 0;
    }
}
