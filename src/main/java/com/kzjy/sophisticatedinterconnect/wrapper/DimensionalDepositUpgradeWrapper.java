package com.kzjy.sophisticatedinterconnect.wrapper;

import com.kzjy.sophisticatedinterconnect.core.InsertOnlyHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositFilterLogic;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.FilteredItemHandler;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;

import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositFilterType;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

public class DimensionalDepositUpgradeWrapper extends DepositUpgradeWrapper {
    public DimensionalDepositUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public void onHandlerInteract(IItemHandler itemHandler, Player player) {
        if (!(itemHandler instanceof InsertOnlyHandler network)) {
            super.onHandlerInteract(itemHandler, player);
            return;
        }
        DepositFilterLogic filterLogic = getFilterLogic();
        AtomicInteger stacksAdded = new AtomicInteger();
        boolean byInventory = filterLogic.getDepositFilterType() == DepositFilterType.INVENTORY;
        if (byInventory) {
            filterLogic.setInventory(network.snapshot());
        }
        try {
            InventoryHelper.transfer(storageWrapper.getInventoryForUpgradeProcessing(),
                    new FilteredItemHandler<>(itemHandler, Collections.singletonList(filterLogic), Collections.emptyList()),
                    s -> stacksAdded.incrementAndGet());
        } finally {
            if (byInventory) {
                filterLogic.setInventory(network);
            }
        }
        int deposited = stacksAdded.get();
        String key = deposited > 0 ? "gui.sophisticatedbackpacks.status.stacks_deposited"
                : "gui.sophisticatedbackpacks.status.nothing_to_deposit";
        player.displayClientMessage(Component.translatable(key, deposited), true);
    }
}
