package com.kzjy.mobackup.core;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** 每 20 tick 重新解析一次绑定目标，目标失效时立即重查。 */
public final class NetworkCache {
    private static final int CHECK_INTERVAL = 20;

    private StorageTarget target;
    private long lastCheck = Long.MIN_VALUE;

    /** 返回可用的目标，没有可用目标时返回 null。 */
    @Nullable
    public StorageTarget get(Level level, ItemStack upgrade) {
        long time = level.getGameTime();
        if (!StorageLinks.isActive(target) || time - lastCheck >= CHECK_INTERVAL || time < lastCheck) {
            lastCheck = time;
            target = StorageLinks.resolve(level, upgrade);
        }
        return StorageLinks.isActive(target) ? target : null;
    }
}
