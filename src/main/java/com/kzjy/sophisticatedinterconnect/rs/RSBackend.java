package com.kzjy.sophisticatedinterconnect.rs;

import com.kzjy.sophisticatedinterconnect.core.StorageTarget;
import com.refinedmods.refinedstorage.api.network.INetwork;
import com.refinedmods.refinedstorage.api.network.security.Permission;
import com.refinedmods.refinedstorage.api.util.Action;
import com.refinedmods.refinedstorage.apiimpl.API;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayerFactory;

import javax.annotation.Nullable;
import java.util.List;

public final class RSBackend {
    public static final String NAMESPACE = "refinedstorage";

    private RSBackend() {}

    @Nullable
    public static StorageTarget at(ServerLevel level, BlockPos pos) {
        INetwork network = API.instance().getNetworkManager(level).getNetwork(pos);
        return network == null ? null : new Target(network, level);
    }

    private record Target(INetwork network, ServerLevel level) implements StorageTarget {
        @Override
        public boolean isActive() {
            return network.canRun();
        }

        @Override
        public boolean canInsert(@Nullable Player player) {
            return isActive() && network.getSecurityManager().hasPermission(Permission.INSERT,
                    player != null ? player : FakePlayerFactory.getMinecraft(level));
        }

        @Override
        public List<ItemStack> contents(Player player) {
            if (!canInsert(player)) {
                return List.of();
            }
            return network.getItemStorageCache().getList().getStacks().stream()
                    .map(entry -> entry.getStack()).filter(stack -> !stack.isEmpty())
                    .map(stack -> stack.copyWithCount(1)).toList();
        }

        @Override
        public ItemStack insert(ItemStack stack, boolean simulate, @Nullable Player player) {
            if (stack.isEmpty() || !canInsert(player)) {
                return stack;
            }
            var remainder = network.insertItem(stack.copy(), stack.getCount(), simulate ? Action.SIMULATE : Action.PERFORM);
            int inserted = stack.getCount() - remainder.getCount();
            if (!simulate && player != null && inserted > 0) {
                network.getItemStorageTracker().changed(player, stack.copyWithCount(inserted));
            }
            return remainder;
        }
    }
}
