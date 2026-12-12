package com.kzjy.mobackup.wrapper;

import com.kzjy.mobackup.core.NetworkCache;
import com.kzjy.mobackup.core.PickupContext;
import com.kzjy.mobackup.core.StorageTarget;
import com.kzjy.mobackup.item.DimensionalMagnetUpgradeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeWrapper;

import java.util.function.Consumer;

/** 拾取的物品优先写入绑定的 RS 网络，失败时进入背包。 */
public class DimensionalPickupUpgradeWrapper extends PickupUpgradeWrapper {
    private final NetworkCache networkCache = new NetworkCache();

    public DimensionalPickupUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public ItemStack pickup(Level level, ItemStack stack, boolean simulate) {
        if (!getFilterLogic().matchesFilter(stack)) {
            return stack;
        }
        // 同时装有次元磁吸时由磁吸负责写入 RS
        if (!storageWrapper.getUpgradeHandler().hasUpgrade(DimensionalMagnetUpgradeItem.TYPE)) {
            StorageTarget target = networkCache.get(level, upgrade);
            if (target != null) {
                stack = target.insert(stack, simulate, PickupContext.current());
                if (stack.isEmpty()) {
                    return stack;
                }
            }
        }
        return storageWrapper.getInventoryForUpgradeProcessing().insertItem(stack, simulate);
    }
}
