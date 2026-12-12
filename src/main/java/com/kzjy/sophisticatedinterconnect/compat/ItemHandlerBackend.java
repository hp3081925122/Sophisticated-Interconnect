package com.kzjy.sophisticatedinterconnect.compat;

import com.kzjy.sophisticatedinterconnect.core.StorageTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;

/** 通过 Forge 物品栏能力写入。目前只对 Tom's Simple Storage 的物品栏连接器开放绑定，无需编译依赖。 */
public final class ItemHandlerBackend {
    private static final ResourceLocation TOMS_CONNECTOR = ResourceLocation.fromNamespaceAndPath("toms_storage", "ts.inventory_connector");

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
        var block = level.getBlockEntity(pos);
        return block == null ? null : new Target(block.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null));
    }

    private record Target(@Nullable IItemHandler handler) implements StorageTarget {
        @Override
        public boolean isActive() {
            return handler != null;
        }

        @Override
        public ItemStack insert(ItemStack stack, boolean simulate, @Nullable Player player) {
            return handler == null || stack.isEmpty() ? stack : ItemHandlerHelper.insertItemStacked(handler, stack, simulate);
        }
    }
}
