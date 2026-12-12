package com.kzjy.mobackup.core;

import com.kzjy.mobackup.compat.AE2Backend;
import com.kzjy.mobackup.compat.ItemHandlerBackend;
import com.kzjy.mobackup.registry.ModDataComponents;
import com.kzjy.mobackup.rs.RSBackend;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

import javax.annotation.Nullable;

/** 绑定坐标的读写，以及按方块类型找到对应的存储后端。RS 与 AE2 的类只在模组已加载时才会被加载。 */
public final class StorageLinks {
    private static final boolean RS_LOADED = ModList.get().isLoaded("refinedstorage");
    private static final boolean AE2_LOADED = ModList.get().isLoaded("ae2");

    private StorageLinks() {
    }

    public static void link(ItemStack stack, GlobalPos pos) {
        stack.set(ModDataComponents.LINKED_NETWORK.get(), pos);
    }

    @Nullable
    public static GlobalPos getLink(ItemStack stack) {
        return stack.get(ModDataComponents.LINKED_NETWORK.get());
    }

    /** 方块是否属于可绑定的存储模组；客户端也能判断。 */
    public static boolean isLinkable(BlockState state) {
        String ns = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace();
        return RS_LOADED && RSBackend.NAMESPACE.equals(ns)
                || AE2_LOADED && AE2Backend.NAMESPACE.equals(ns)
                || ItemHandlerBackend.isTomsConnector(state);
    }

    /** 读取升级绑定的目标；目标维度不存在或区块未加载时返回 null。 */
    @Nullable
    public static StorageTarget resolve(Level level, ItemStack stack) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        GlobalPos link = getLink(stack);
        if (link == null) {
            return null;
        }
        ServerLevel target = serverLevel.getServer().getLevel(link.dimension());
        if (target == null || !target.isLoaded(link.pos())) {
            return null;
        }
        return at(target, link.pos());
    }

    @Nullable
    public static StorageTarget at(ServerLevel level, BlockPos pos) {
        if (RS_LOADED) {
            StorageTarget t = RSBackend.at(level, pos);
            if (t != null) {
                return t;
            }
        }
        if (AE2_LOADED) {
            StorageTarget t = AE2Backend.at(level, pos);
            if (t != null) {
                return t;
            }
        }
        return ItemHandlerBackend.at(level, pos);
    }

    public static boolean isActive(@Nullable StorageTarget target) {
        return target != null && target.isActive();
    }
}
