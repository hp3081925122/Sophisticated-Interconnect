package com.kzjy.sophisticatedinterconnect;

import com.kzjy.sophisticatedinterconnect.core.DepositInteractionHandler;
import com.kzjy.sophisticatedinterconnect.core.PickupContext;
import com.kzjy.sophisticatedinterconnect.item.NetworkLinkedItem;
import com.kzjy.sophisticatedinterconnect.registry.ModCreativeModeTabs;
import com.kzjy.sophisticatedinterconnect.registry.ModDataComponents;
import com.kzjy.sophisticatedinterconnect.registry.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerRegistry;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ContentsFilteredUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeWrapper;
import org.slf4j.Logger;

@Mod(SophisticatedInterconnect.MOD_ID)
public final class SophisticatedInterconnect {
    public static final String MOD_ID = "sophisticatedinterconnect";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final UpgradeContainerType<PickupUpgradeWrapper, ContentsFilteredUpgradeContainer<PickupUpgradeWrapper>> DIMENSIONAL_PICKUP_TYPE =
            new UpgradeContainerType<>(ContentsFilteredUpgradeContainer::new);
    public static final UpgradeContainerType<MagnetUpgradeWrapper, MagnetUpgradeContainer> DIMENSIONAL_MAGNET_TYPE =
            new UpgradeContainerType<>(MagnetUpgradeContainer::new);
    public static final UpgradeContainerType<DepositUpgradeWrapper, DepositUpgradeContainer> DIMENSIONAL_DEPOSIT_TYPE =
            new UpgradeContainerType<>(DepositUpgradeContainer::new);

    public SophisticatedInterconnect(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.COMMON_SPEC, "SophisticatedInterconnect-common.toml");

        ModDataComponents.register(modEventBus);
        ModItems.register(modEventBus);
        ModCreativeModeTabs.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::modifyDefaultComponents);

        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, SophisticatedInterconnect::onPickupPre);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SophisticatedInterconnect::clearPickupContext);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, DepositInteractionHandler::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, NetworkLinkedItem::onRightClickBlock);
    }

    public static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            UpgradeContainerRegistry.register(ModItems.DIMENSIONAL_MAGNET_UPGRADE.getId(), DIMENSIONAL_MAGNET_TYPE);
            UpgradeContainerRegistry.register(ModItems.DIMENSIONAL_PICKUP_UPGRADE.getId(), DIMENSIONAL_PICKUP_TYPE);
            UpgradeContainerRegistry.register(ModItems.DIMENSIONAL_DEPOSIT_UPGRADE.getId(), DIMENSIONAL_DEPOSIT_TYPE);
        });
    }

    private void modifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        event.modify(ModItems.DIMENSIONAL_MAGNET_UPGRADE.get(), b -> b.set(DataComponents.RARITY, Rarity.EPIC));
        event.modify(ModItems.DIMENSIONAL_PICKUP_UPGRADE.get(), b -> b.set(DataComponents.RARITY, Rarity.EPIC));
        event.modify(ModItems.DIMENSIONAL_DEPOSIT_UPGRADE.get(), b -> b.set(DataComponents.RARITY, Rarity.EPIC));
    }

    // 拾取前记录玩家，供次元拾取升级标记插入者
    private static void onPickupPre(ItemEntityPickupEvent.Pre event) {
        PickupContext.push(event);
    }

    private static void clearPickupContext(ItemEntityPickupEvent.Pre event) {
        PickupContext.pop();
    }
}
