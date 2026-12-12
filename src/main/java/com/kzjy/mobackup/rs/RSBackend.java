package com.kzjy.mobackup.rs;

import com.kzjy.mobackup.core.StorageTarget;
import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.energy.EnergyNetworkComponent;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.api.storage.PlayerActor;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemTargetBlockEntity;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** Refined Storage 2 后端。只能在 RS 已加载时调用。 */
public final class RSBackend {
    public static final String NAMESPACE = "refinedstorage";

    private RSBackend() {
    }

    @Nullable
    public static StorageTarget at(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof NetworkItemTargetBlockEntity be) {
            Network network = be.getNetworkForItem();
            return network != null ? new Target(network) : null;
        }
        return null;
    }

    private record Target(Network network) implements StorageTarget {
        @Override
        public boolean isActive() {
            EnergyNetworkComponent energy = network.getComponent(EnergyNetworkComponent.class);
            return energy == null || energy.getStored() > 0;
        }

        @Override
        public ItemStack insert(ItemStack stack, boolean simulate, @Nullable Player player) {
            if (stack.isEmpty()) {
                return stack;
            }
            StorageNetworkComponent storage = network.getComponent(StorageNetworkComponent.class);
            if (storage == null) {
                return stack;
            }
            Actor actor = player != null ? new PlayerActor(player) : Actor.EMPTY;
            long inserted = storage.insert(ItemResource.ofItemStack(stack), stack.getCount(),
                    simulate ? Action.SIMULATE : Action.EXECUTE, actor);
            if (inserted <= 0) {
                return stack;
            }
            return stack.copyWithCount(stack.getCount() - (int) Math.min(inserted, stack.getCount()));
        }
    }
}
