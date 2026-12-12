package com.kzjy.sophisticatedinterconnect.core;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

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

    public ItemStack insert(Level level, ItemStack upgrade, @Nullable Player player,
                            ItemStack stack, boolean simulate) {
        StorageTarget target = get(level, upgrade, player);
        return target == null ? stack : target.insert(stack, simulate, player);
    }

    @Nullable
    private StorageTarget get(Level level, ItemStack upgrade, @Nullable Player player) {
        GlobalPos link = StorageLinks.getLink(upgrade);
        UUID id = upgrade.get(ModDataComponents.ENDPOINT.get());
        if (link == null || id == null || level.isClientSide) {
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
