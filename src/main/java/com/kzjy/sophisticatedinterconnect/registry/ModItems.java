package com.kzjy.sophisticatedinterconnect.registry;

import com.kzjy.sophisticatedinterconnect.Config;
import com.kzjy.sophisticatedinterconnect.SophisticatedInterconnect;
import com.kzjy.sophisticatedinterconnect.item.DimensionalDepositUpgradeItem;
import com.kzjy.sophisticatedinterconnect.item.DimensionalMagnetUpgradeItem;
import com.kzjy.sophisticatedinterconnect.item.DimensionalPickupUpgradeItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import static net.p3pp3rf1y.sophisticatedbackpacks.Config.SERVER;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SophisticatedInterconnect.MOD_ID);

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
        ITEMS.addAlias(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mobackup", "dimensional_pickup_upgrade"), SophisticatedInterconnect.rl("dimensional_pickup_upgrade"));
        ITEMS.addAlias(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mobackup", "dimensional_magnet_upgrade"), SophisticatedInterconnect.rl("dimensional_magnet_upgrade"));
        ITEMS.addAlias(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mobackup", "dimensional_deposit_upgrade"), SophisticatedInterconnect.rl("dimensional_deposit_upgrade"));
        ITEMS.register(bus);
    }
}
