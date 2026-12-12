package com.kzjy.mobackup.registry;

import com.kzjy.mobackup.MoBackup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MoBackup.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MO_BACKUP_TAB = CREATIVE_MODE_TABS.register(
            "mobackup_tab", () -> CreativeModeTab.builder()
                    .icon(() -> ModItems.DIMENSIONAL_MAGNET_UPGRADE.get().getDefaultInstance())
                    .title(Component.translatable("creativetab.mobackup_tab"))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.DIMENSIONAL_MAGNET_UPGRADE.get());
                        output.accept(ModItems.DIMENSIONAL_PICKUP_UPGRADE.get());
                        output.accept(ModItems.DIMENSIONAL_DEPOSIT_UPGRADE.get());
                    })
                    .build());

    private ModCreativeModeTabs() {
    }

    public static void register(IEventBus bus) {
        CREATIVE_MODE_TABS.register(bus);
    }
}
