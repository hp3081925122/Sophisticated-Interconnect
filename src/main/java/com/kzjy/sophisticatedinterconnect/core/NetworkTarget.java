package com.kzjy.sophisticatedinterconnect.core;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import org.jspecify.annotations.Nullable;
import java.util.function.Consumer;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** 仅支持模拟与执行的网络在最外层事务提交后才真正写入。 */
public interface NetworkTarget extends StorageTarget {
    ItemStack insert(ItemStack stack, boolean simulate, @Nullable Player player);

    @Override
    default int insert(ItemResource resource, int amount, TransactionContext tx,
                       @Nullable Player player, Consumer<ItemStack> recover) {
        if (amount <= 0 || resource.isEmpty()) return 0;
        int accepted = amount - insert(resource.toStack(amount), true, player).getCount();
        if (accepted <= 0) return 0;
        new SnapshotJournal<Integer>() {
            @Override
            protected Integer createSnapshot() {
                return accepted;
            }

            @Override
            protected void revertToSnapshot(Integer snapshot) {
                // 尚未写入网络，取消事务无需补偿。
            }

            @Override
            protected void onRootCommit(Integer snapshot) {
                ItemStack left = insert(resource.toStack(snapshot), false, player);
                if (!left.isEmpty()) recover.accept(left);
            }
        }.updateSnapshots(tx);
        return accepted;
    }
}
