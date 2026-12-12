package com.kzjy.sophisticatedinterconnect.registry;

import com.kzjy.sophisticatedinterconnect.SophisticatedInterconnect;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, SophisticatedInterconnect.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> ENDPOINT =
            COMPONENTS.register("endpoint", () -> DataComponentType.<UUID>builder()
                    .persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC).build());

    /** 升级绑定的目标位置。 */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> LINKED_NETWORK =
            COMPONENTS.register("linked_network", () -> DataComponentType.<GlobalPos>builder()
                    .persistent(GlobalPos.CODEC)
                    .networkSynchronized(GlobalPos.STREAM_CODEC)
                    .build());

    private ModDataComponents() {
    }

    public static void register(IEventBus bus) {
        COMPONENTS.addAlias(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mobackup", "linked_network"), SophisticatedInterconnect.rl("linked_network"));
        COMPONENTS.addAlias(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mobackup", "endpoint"), SophisticatedInterconnect.rl("endpoint"));
        COMPONENTS.register(bus);
    }
}
