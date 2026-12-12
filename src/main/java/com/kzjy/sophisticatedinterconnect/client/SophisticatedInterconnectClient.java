package com.kzjy.sophisticatedinterconnect.client;

import com.kzjy.sophisticatedinterconnect.SophisticatedInterconnect;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackButtonDefinitions;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeTab;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeGuiManager;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ContentsFilteredUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeTab;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeTab;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeWrapper;

import static net.p3pp3rf1y.sophisticatedbackpacks.Config.SERVER;

@EventBusSubscriber(modid = SophisticatedInterconnect.MOD_ID, value = Dist.CLIENT)
public final class SophisticatedInterconnectClient {
    private SophisticatedInterconnectClient() {
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            UpgradeGuiManager.registerTab(SophisticatedInterconnect.DIMENSIONAL_PICKUP_TYPE, SophisticatedInterconnectClient::pickupTab);
            UpgradeGuiManager.registerTab(SophisticatedInterconnect.DIMENSIONAL_MAGNET_TYPE, SophisticatedInterconnectClient::magnetTab);
            UpgradeGuiManager.registerTab(SophisticatedInterconnect.DIMENSIONAL_DEPOSIT_TYPE, DepositUpgradeTab.Advanced::new);
        });
    }

    private static PickupUpgradeTab.Advanced pickupTab(ContentsFilteredUpgradeContainer<PickupUpgradeWrapper> container,
                                                       Position position, StorageScreenBase<?> screen) {
        return new PickupUpgradeTab.Advanced(container, position, screen,
                SERVER.advancedPickupUpgrade.slotsInRow.get(), BackpackButtonDefinitions.BACKPACK_CONTENTS_FILTER_TYPE);
    }

    private static MagnetUpgradeTab.Advanced magnetTab(MagnetUpgradeContainer container, Position position,
                                                       StorageScreenBase<?> screen) {
        return new MagnetUpgradeTab.Advanced(container, position, screen,
                SERVER.advancedMagnetUpgrade.slotsInRow.get(), BackpackButtonDefinitions.BACKPACK_CONTENTS_FILTER_TYPE);
    }
}
