package com.kzjy.sophisticatedinterconnect.wrapper;

import com.kzjy.sophisticatedinterconnect.core.InsertOnlyHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositFilterLogic;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;

import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositFilterType;
import java.util.function.Consumer;

public class DimensionalDepositUpgradeWrapper extends DepositUpgradeWrapper {
    public DimensionalDepositUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public void onHandlerInteract(ResourceHandler<ItemResource> itemHandler, Player player) {
        if (!(itemHandler instanceof InsertOnlyHandler network)) {
            super.onHandlerInteract(itemHandler, player);
            return;
        }
        DepositFilterLogic filterLogic = getFilterLogic();
        if (filterLogic.getDepositFilterType() == DepositFilterType.INVENTORY) {
            network.snapshot();
            filterLogic.setInventory(network);
        }
        int deposited = 0;
        var source = storageWrapper.getInventoryForUpgradeProcessing();
        // 每格单独提交，下一格再模拟时能看到网络的最新容量。
        for (int slot = 0; slot < source.size(); slot++) {
            var resource = source.getResource(slot);
            if (resource.isEmpty() || !filterLogic.matchesFilter(resource)) continue;
            try (var tx = Transaction.openRoot()) {
                int accepted = network.insert(0, resource, source.getAmountAsInt(slot), tx);
                if (accepted == 0 || source.extract(slot, resource, accepted, tx) != accepted) continue;
                tx.commit();
                deposited++;
            }
        }
        String key = deposited > 0 ? "gui.sophisticatedbackpacks.status.stacks_deposited"
                : "gui.sophisticatedbackpacks.status.nothing_to_deposit";
        player.sendOverlayMessage(Component.translatable(key, deposited));
    }
}
