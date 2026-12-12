package com.kzjy.sophisticatedinterconnect.core;

import com.kzjy.sophisticatedinterconnect.compat.AE2Backend;
import com.kzjy.sophisticatedinterconnect.compat.ItemHandlerBackend;
import com.kzjy.sophisticatedinterconnect.rs.RSBackend;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;
import com.kzjy.sophisticatedinterconnect.SophisticatedInterconnect;

/** 绑定坐标的读写，以及按方块类型找到对应的存储后端。RS 与 AE2 的类只在模组已加载时才会被加载。 */
public final class StorageLinks {
    private static final boolean RS_LOADED = ModList.get().isLoaded("refinedstorage");
    private static final boolean AE2_LOADED = ModList.get().isLoaded("ae2");

    private StorageLinks() {
    }

    private static final String ENDPOINT = "sophisticatedinterconnect:endpoint";

    public static boolean link(ItemStack stack, ServerLevel level, BlockPos pos, Player player) {
        var block = level.getBlockEntity(pos);
        StorageTarget target = at(level, pos);
        if (block == null || !level.mayInteract(player, pos) || target == null || !target.canInsert(player)) {
            return false;
        }
        var data = block.getPersistentData();
        if (!data.hasUUID(ENDPOINT)) {
            data.putUUID(ENDPOINT, data.hasUUID("mobackup:endpoint") ? data.getUUID("mobackup:endpoint") : UUID.randomUUID());
            block.setChanged();
        }
        var tag = stack.getOrCreateTag();
        tag.putUUID(ENDPOINT, data.getUUID(ENDPOINT));
        tag.putString("Dimension", level.dimension().location().toString());
        tag.putLong("BoundPosition", pos.asLong());
        SophisticatedInterconnect.LOGGER.debug("Linked storage at {} in {}", pos, level.dimension().location());
        return true;
    }

    @Nullable
    public static GlobalPos getLink(ItemStack stack) {
        var tag = stack.getTag();
        if (tag == null || !tag.contains("BoundPosition")) {
            return null;
        }
        var dimension = net.minecraft.resources.ResourceLocation.tryParse(tag.getString("Dimension"));
        return dimension == null ? null : GlobalPos.of(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.DIMENSION, dimension), BlockPos.of(tag.getLong("BoundPosition")));
    }

    @Nullable
    public static UUID endpoint(ItemStack stack) {
        var tag = stack.getTag();
        return tag != null && tag.hasUUID(ENDPOINT) ? tag.getUUID(ENDPOINT) : null;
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
    public static StorageTarget resolve(Level level, ItemStack stack, @Nullable Player player) {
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
        var block = target.getBlockEntity(link.pos());
        UUID id = endpoint(stack);
        if (block == null || id == null || !matchesEndpoint(block.getPersistentData(), id)
                || player != null && !target.mayInteract(player, link.pos())) {
            return null;
        }
        return at(target, link.pos());
    }

    @Nullable
    public static StorageTarget at(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return null;
        }
        String namespace = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getNamespace();
        if (RS_LOADED && RSBackend.NAMESPACE.equals(namespace)) {
            return RSBackend.at(level, pos);
        }
        if (AE2_LOADED && AE2Backend.NAMESPACE.equals(namespace)) {
            return AE2Backend.at(level, pos);
        }
        return ItemHandlerBackend.at(level, pos);
    }

    private static boolean matchesEndpoint(net.minecraft.nbt.CompoundTag data, UUID id) {
        String key = data.hasUUID(ENDPOINT) ? ENDPOINT : "mobackup:endpoint";
        return data.hasUUID(key) && id.equals(data.getUUID(key));
    }

    public static boolean isActive(@Nullable StorageTarget target) {
        return target != null && target.isActive();
    }
}
