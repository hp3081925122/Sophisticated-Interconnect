package com.kzjy.sophisticatedinterconnect.core;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.minecraft.world.entity.item.ItemEntity;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.player.Player;
import com.kzjy.sophisticatedinterconnect.registry.ModDataComponents;
import com.kzjy.sophisticatedinterconnect.SophisticatedInterconnect;
import java.util.Objects;
import java.util.UUID;

/** 只缓存短时失败，成功写入前始终重新取得当前方块的网络。 */
public final class NetworkCache {
    private GlobalPos failed;
    private UUID endpoint;
    private UUID actor;
    private long failedAt;

    public int insert(Level level, ItemStack upgrade, @Nullable Player player, IStorageWrapper backpack,
                      ItemResource resource, int amount, TransactionContext tx) {
        StorageTarget target = get(level, upgrade, player);
        var inventory = backpack.getInventoryForUpgradeProcessing();
        GlobalPos link = StorageLinks.getLink(upgrade);
        int sent = target == null ? 0 : target.insert(resource, amount, tx, player, left -> {
            // 网络容量在模拟后变化时，先退回背包，再交给玩家或留在绑定点。
            try (var retry = Transaction.openRoot()) {
                left.shrink(inventory.insert(resource, left.getCount(), retry));
                retry.commit();
            }
            if (left.isEmpty()) return;
            if (player != null) {
                player.getInventory().placeItemBackInInventory(left);
            } else if (link != null && level instanceof ServerLevel server) {
                var destination = server.getServer().getLevel(link.dimension());
                var pos = link.pos();
                if (destination == null) destination = server;
                destination.addFreshEntity(new ItemEntity(destination, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, left));
            }
        });
        return sent == amount ? sent : sent + inventory.insert(resource, amount - sent, tx);
    }

    @Nullable
    private StorageTarget get(Level level, ItemStack upgrade, @Nullable Player player) {
        GlobalPos link = StorageLinks.getLink(upgrade);
        UUID id = upgrade.get(ModDataComponents.ENDPOINT.get());
        if (link == null || id == null || level.isClientSide()) {
            return null;
        }
        long now = level.getGameTime();
        UUID current = player == null ? null : player.getUUID();
        if (link.equals(failed) && id.equals(endpoint) && Objects.equals(current, actor)
                && now >= failedAt && now - failedAt < 10) {
            return null;
        }
        StorageTarget target = StorageLinks.resolve(level, upgrade, player);
        if (StorageLinks.isActive(target)) {
            failed = null;
            return target;
        }
        if (!link.equals(failed)) {
            SophisticatedInterconnect.LOGGER.debug("Storage endpoint unavailable at {}, falling back to backpack", link);
        }
        failed = link;
        endpoint = id;
        actor = current;
        failedAt = now;
        return null;
    }
}
