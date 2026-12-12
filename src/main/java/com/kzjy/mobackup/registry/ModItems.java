package com.kzjy.mobackup.registry;

import com.kzjy.mobackup.Config;
import com.kzjy.mobackup.MoBackup;
import com.kzjy.mobackup.item.DimensionalDepositUpgradeItem;
import com.kzjy.mobackup.item.DimensionalMagnetUpgradeItem;
import com.kzjy.mobackup.item.DimensionalPickupUpgradeItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import static net.p3pp3rf1y.sophisticatedbackpacks.Config.SERVER;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MoBackup.MOD_ID);

    public static final DeferredItem<DimensionalMagnetUpgradeItem> DIMENSIONAL_MAGNET_UPGRADE = ITEMS.register(
            "dimensional_magnet_upgrade",
            () -> new DimensionalMagnetUpgradeItem(Config.COMMON.dimensionalMagnetRange::get,
                    SERVER.advancedMagnetUpgrade.filterSlots::get, SERVER.maxUpgradesPerStorage));

    public static final DeferredItem<DimensionalPickupUpgradeItem> DIMENSIONAL_PICKUP_UPGRADE = ITEMS.register(
            "dimensional_pickup_upgrade",
            () -> new DimensionalPickupUpgradeItem(SERVER.advancedPickupUpgrade.filterSlots::get,
                    SERVER.maxUpgradesPerStorage));

    public static final DeferredItem<DimensionalDepositUpgradeItem> DIMENSIONAL_DEPOSIT_UPGRADE = ITEMS.register(
            "dimensional_deposit_upgrade",
            () -> new DimensionalDepositUpgradeItem(SERVER.advancedDepositUpgrade.filterSlots::get));

    private ModItems() {
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
