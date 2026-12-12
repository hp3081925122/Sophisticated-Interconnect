package com.kzjy.mobackup.compat;

import com.kzjy.mobackup.core.StorageTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;

/** 通过 NeoForge 物品栏能力写入。目前只对 Tom's Simple Storage 的物品栏连接器开放绑定，无需编译依赖。 */
public final class ItemHandlerBackend {
    private static final ResourceLocation TOMS_CONNECTOR = ResourceLocation.fromNamespaceAndPath("toms_storage", "inventory_connector");

    private ItemHandlerBackend() {
    }

    public static boolean isTomsConnector(BlockState state) {
        return TOMS_CONNECTOR.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }

    @Nullable
    public static StorageTarget at(ServerLevel level, BlockPos pos) {
        if (!isTomsConnector(level.getBlockState(pos))) {
            return null;
        }
        return new Target(BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, level, pos, null));
    }

    private record Target(BlockCapabilityCache<IItemHandler, ?> cache) implements StorageTarget {
        @Override
        public boolean isActive() {
            return cache.getCapability() != null;
        }

        @Override
        public ItemStack insert(ItemStack stack, boolean simulate, @Nullable Player player) {
            IItemHandler handler = cache.getCapability();
            return handler == null || stack.isEmpty() ? stack : ItemHandlerHelper.insertItemStacked(handler, stack, simulate);
        }
    }
}
