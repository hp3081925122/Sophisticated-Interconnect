package com.kzjy.sophisticatedinterconnect.compat;

import com.kzjy.sophisticatedinterconnect.core.StorageTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.capabilities.Capabilities;

import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.neoforged.neoforge.transfer.ResourceHandler;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/** 通过 NeoForge 物品栏能力写入。目前只对 Tom's Simple Storage 的物品栏连接器开放绑定，无需编译依赖。 */
public final class ItemHandlerBackend {
    private static final Identifier TOMS_CONNECTOR = Identifier.fromNamespaceAndPath("toms_storage", "inventory_connector");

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
        return new Target(level.getCapability(Capabilities.Item.BLOCK, pos, null));
    }

    private record Target(@Nullable ResourceHandler<ItemResource> handler) implements StorageTarget {
        @Override
        public boolean isActive() {
            return handler != null;
        }

        @Override
        public int insert(ItemResource resource, int amount, TransactionContext tx,
                          @Nullable Player player, Consumer<ItemStack> recover) {
            return handler == null ? 0 : handler.insert(resource, amount, tx);
        }
    }
}
