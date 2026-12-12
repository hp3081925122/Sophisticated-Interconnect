package com.kzjy.sophisticatedinterconnect.wrapper;

import com.kzjy.sophisticatedinterconnect.core.NetworkCache;
import com.kzjy.sophisticatedinterconnect.core.PickupContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeWrapper;

import java.util.function.Consumer;

/** 拾取的物品优先写入绑定的存储网络，失败时进入背包。 */
public class DimensionalPickupUpgradeWrapper extends PickupUpgradeWrapper {
    private final NetworkCache networkCache = new NetworkCache();

    public DimensionalPickupUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public ItemStack pickup(Level level, ItemStack stack, boolean simulate) {
        if (PickupContext.blocked() || !getFilterLogic().matchesFilter(stack)) {
            return stack;
        }
        ItemStack left = networkCache.insert(level, upgrade, PickupContext.current(), stack, simulate);
        return left.isEmpty() ? left : storageWrapper.getInventoryForUpgradeProcessing().insertItem(left, simulate);
    }
}
