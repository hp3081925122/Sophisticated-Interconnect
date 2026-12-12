package com.kzjy.mobackup.wrapper;

import com.kzjy.mobackup.core.InsertOnlyHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositFilterLogic;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.FilteredItemHandler;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;

import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

public class DimensionalDepositUpgradeWrapper extends DepositUpgradeWrapper {
    public DimensionalDepositUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public void onHandlerInteract(IItemHandler itemHandler, Player player) {
        if (!(itemHandler instanceof InsertOnlyHandler)) {
            super.onHandlerInteract(itemHandler, player);
            return;
        }
        // RS 处理器不暴露库存内容，“按目标库存过滤”在这里不改写过滤源
        DepositFilterLogic filterLogic = getFilterLogic();
        AtomicInteger stacksAdded = new AtomicInteger();
        InventoryHelper.transfer(storageWrapper.getInventoryForUpgradeProcessing(),
                new FilteredItemHandler<>(itemHandler, Collections.singletonList(filterLogic), Collections.emptyList()),
                s -> stacksAdded.incrementAndGet());
        int deposited = stacksAdded.get();
        String key = deposited > 0 ? "gui.sophisticatedbackpacks.status.stacks_deposited"
                : "gui.sophisticatedbackpacks.status.nothing_to_deposit";
        player.displayClientMessage(Component.translatable(key, deposited), true);
    }
}
