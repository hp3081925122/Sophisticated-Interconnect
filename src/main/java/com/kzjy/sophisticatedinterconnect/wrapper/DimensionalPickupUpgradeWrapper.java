package com.kzjy.sophisticatedinterconnect.wrapper;

import com.kzjy.sophisticatedinterconnect.core.NetworkCache;
import com.kzjy.sophisticatedinterconnect.core.PickupContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeWrapper;

import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import java.util.function.Consumer;

/** 拾取的物品优先写入绑定的存储网络，失败时进入背包。 */
public class DimensionalPickupUpgradeWrapper extends PickupUpgradeWrapper {
    private final NetworkCache networkCache = new NetworkCache();

    public DimensionalPickupUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public int pickup(Level level, ItemResource resource, int amount, TransactionContext tx) {
        if (PickupContext.blocked() || !getFilterLogic().matchesFilter(resource)) {
            return 0;
        }
        return networkCache.insert(level, upgrade, PickupContext.current(), storageWrapper, resource, amount, tx);
    }
}
