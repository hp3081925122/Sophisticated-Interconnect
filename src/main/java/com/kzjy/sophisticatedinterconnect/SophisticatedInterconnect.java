package com.kzjy.sophisticatedinterconnect;

import com.kzjy.sophisticatedinterconnect.registry.ModCreativeModeTabs;
import com.kzjy.sophisticatedinterconnect.registry.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import java.util.Objects;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerRegistry;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ContentsFilteredUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeContainer;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeWrapper;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@Mod(SophisticatedInterconnect.MOD_ID)
public class SophisticatedInterconnect {
    public static final String MOD_ID = "sophisticatedinterconnect";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SophisticatedInterconnect(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();

        // 注册配置
        registerConfig();

        // 注册物品和创造模式标签
        ModItems.register(modEventBus);
        ModCreativeModeTabs.register(modEventBus);

        // 注册生命周期事件监听
        modEventBus.addListener(this::commonSetup);

        // 注册 Forge 事件总线
        MinecraftForge.EVENT_BUS.register(this);
    }

    /**
     * 通用初始化阶段
     * 用于注册升级容器类型
     */
    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            UpgradeContainerRegistry.register(Objects.requireNonNull(ModItems.DIMENSIONAL_MAGNET_UPGRADE.getId()),
                    DIMENSIONAL_MAGNET_TYPE);
            UpgradeContainerRegistry.register(Objects.requireNonNull(ModItems.DIMENSIONAL_PICKUP_UPGRADE.getId()),
                    DIMENSIONAL_PICKUP_TYPE);
            UpgradeContainerRegistry.register(Objects.requireNonNull(ModItems.DIMENSIONAL_DEPOSIT_UPGRADE.getId()),
                    DIMENSIONAL_DEPOSIT_TYPE);
        });
    }


    public static ResourceLocation rl(String path) {
        return ResourceLocation.tryBuild(MOD_ID, path);
    }

    // 定义升级容器类型
    public static final UpgradeContainerType<PickupUpgradeWrapper, ContentsFilteredUpgradeContainer<PickupUpgradeWrapper>> DIMENSIONAL_PICKUP_TYPE = new UpgradeContainerType<>(
            ContentsFilteredUpgradeContainer::new);
    public static final UpgradeContainerType<net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper, MagnetUpgradeContainer> DIMENSIONAL_MAGNET_TYPE = new UpgradeContainerType<>(
            MagnetUpgradeContainer::new);
    public static final UpgradeContainerType<DepositUpgradeWrapper, DepositUpgradeContainer> DIMENSIONAL_DEPOSIT_TYPE = new UpgradeContainerType<>(
            DepositUpgradeContainer::new);

    @SuppressWarnings("removal")
    private void registerConfig() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.COMMON_SPEC,
                "SophisticatedInterconnect-common.toml");
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public void onPickupPre(EntityItemPickupEvent event) {
        com.kzjy.sophisticatedinterconnect.core.PickupContext.push(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void clearPickupContext(EntityItemPickupEvent event) {
        com.kzjy.sophisticatedinterconnect.core.PickupContext.pop();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRightClickBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        com.kzjy.sophisticatedinterconnect.item.NetworkLinkedItem.onRightClickBlock(event);
        if (!event.isCanceled()) {
            com.kzjy.sophisticatedinterconnect.core.DepositInteractionHandler.onRightClickBlock(event);
        }
    }

    @SubscribeEvent
    public void remapLegacyItems(net.minecraftforge.registries.MissingMappingsEvent event) {
        for (var mapping : event.getMappings(net.minecraft.core.registries.Registries.ITEM, "mobackup")) {
            for (var item : ModItems.ITEMS.getEntries()) {
                if (item.getId().getPath().equals(mapping.getKey().getPath())) {
                    mapping.remap(item.get());
                }
            }
        }
    }

    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = com.kzjy.sophisticatedinterconnect.SophisticatedInterconnect.MOD_ID, value = net.minecraftforge.api.distmarker.Dist.CLIENT, bus = net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD)
    public static class ClientModEvents {
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void clientSetup(final net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeGuiManager.registerTab(
                        com.kzjy.sophisticatedinterconnect.SophisticatedInterconnect.DIMENSIONAL_PICKUP_TYPE,
                        (net.p3pp3rf1y.sophisticatedcore.upgrades.ContentsFilteredUpgradeContainer<net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeWrapper> uc,
                                net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position p,
                                net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase<?> s) ->
                                new net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeTab.Advanced(
                                        uc, p, s,
                                        net.p3pp3rf1y.sophisticatedbackpacks.Config.SERVER.advancedPickupUpgrade.slotsInRow.get(),
                                        net.p3pp3rf1y.sophisticatedbackpacks.client.gui.SBPButtonDefinitions.BACKPACK_CONTENTS_FILTER_TYPE));

                net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeGuiManager.registerTab(
                        com.kzjy.sophisticatedinterconnect.SophisticatedInterconnect.DIMENSIONAL_MAGNET_TYPE,
                        (net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeContainer uc,
                                net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position p,
                                net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase<?> s) ->
                                new net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeTab.Advanced(
                                        uc, p, s,
                                        net.p3pp3rf1y.sophisticatedbackpacks.Config.SERVER.advancedMagnetUpgrade.slotsInRow.get(),
                                        net.p3pp3rf1y.sophisticatedbackpacks.client.gui.SBPButtonDefinitions.BACKPACK_CONTENTS_FILTER_TYPE));

                net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeGuiManager.registerTab(
                        com.kzjy.sophisticatedinterconnect.SophisticatedInterconnect.DIMENSIONAL_DEPOSIT_TYPE,
                        (net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeContainer uc,
                                net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position p,
                                net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase<?> s) ->
                                new net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeTab.Advanced(uc, p, s));
            });
        }
    }
}
