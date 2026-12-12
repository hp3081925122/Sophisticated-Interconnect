package com.kzjy.sophisticatedinterconnect.item;

import com.kzjy.sophisticatedinterconnect.wrapper.DimensionalDepositUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeItem;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

import java.util.function.IntSupplier;

public class DimensionalDepositUpgradeItem extends DepositUpgradeItem {
    private static final UpgradeType<DepositUpgradeWrapper> TYPE = new UpgradeType<>(DimensionalDepositUpgradeWrapper::new);

    public DimensionalDepositUpgradeItem(IntSupplier filterSlotCount, Properties properties) {
        super(filterSlotCount, properties);
    }

    @Override
    public UpgradeType<DepositUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public int getUpgradesPerStorage(String storageType) {
        return 1;
    }

    @Override
    public int getUpgradesInGroupPerStorage(String storageType) {
        return 1;
    }
}
