package com.kzjy.mobackup.wrapper;

import com.kzjy.mobackup.core.NetworkCache;
import com.kzjy.mobackup.core.PickupContext;
import com.kzjy.mobackup.core.StorageTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModFluids;
import net.p3pp3rf1y.sophisticatedcore.inventory.IItemHandlerSimpleInserter;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.util.XpHelper;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/** 吸附的物品优先写入绑定的存储网络，失败时进入背包；经验球行为与普通磁吸一致。 */
public class DimensionalMagnetUpgradeWrapper extends MagnetUpgradeWrapper {
    private static final String PREVENT_REMOTE_MOVEMENT = "PreventRemoteMovement";
    private static final String ALLOW_MACHINE_MOVEMENT = "AllowMachineRemoteMovement";
    private static final int COOLDOWN_TICKS = 10;
    private static final int FULL_COOLDOWN_TICKS = 40;
    private static final int NEVER_PICKUP_DELAY = 32767;

    private final NetworkCache networkCache = new NetworkCache();

    public DimensionalMagnetUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public void tick(@Nullable Entity entity, Level level, BlockPos pos) {
        if (isInCooldown(level)) {
            return;
        }
        int cooldown = shouldPickupItems() ? pickupItems(entity, level, pos) : FULL_COOLDOWN_TICKS;
        if (shouldPickupXp() && canFillStorageWithXp()) {
            cooldown = Math.min(cooldown, pickupXpOrbs(entity, level, pos));
        }
        setCooldown(level, cooldown);
    }

    @Override
    public ItemStack pickup(Level level, ItemStack stack, boolean simulate) {
        if (!shouldPickupItems() || !getFilterLogic().matchesFilter(stack)) {
            return stack;
        }
        StorageTarget target = networkCache.get(level, upgrade);
        if (target != null) {
            stack = target.insert(stack, simulate, PickupContext.current());
            if (stack.isEmpty()) {
                return stack;
            }
        }
        return storageWrapper.getInventoryForUpgradeProcessing().insertItem(stack, simulate);
    }

    private int radius() {
        return upgradeItem.getRadius();
    }

    private boolean canFillStorageWithXp() {
        return storageWrapper.getFluidHandler().map(handler -> handler.fill(ModFluids.EXPERIENCE_TAG, 1,
                ModFluids.XP_STILL.get(), IFluidHandler.FluidAction.SIMULATE) > 0).orElse(false);
    }

    private int pickupXpOrbs(@Nullable Entity entity, Level level, BlockPos pos) {
        List<ExperienceOrb> orbs = level.getEntitiesOfClass(ExperienceOrb.class, new AABB(pos).inflate(radius()), e -> true);
        if (orbs.isEmpty()) {
            return COOLDOWN_TICKS;
        }
        for (ExperienceOrb orb : orbs) {
            if (orb.isAlive() && !canNotPickup(orb, entity) && !tryToFillTank(orb, entity, level)) {
                return FULL_COOLDOWN_TICKS;
            }
        }
        return COOLDOWN_TICKS;
    }

    private boolean tryToFillTank(ExperienceOrb orb, @Nullable Entity entity, Level level) {
        int amount = XpHelper.experienceToLiquid(orb.getValue());
        return storageWrapper.getFluidHandler().map(handler -> {
            int added = handler.fill(ModFluids.EXPERIENCE_TAG, amount, ModFluids.XP_STILL.get(), IFluidHandler.FluidAction.EXECUTE);
            if (added <= 0) {
                return false;
            }
            Vec3 orbPos = orb.position();
            orb.value = 0;
            orb.discard();
            if (entity instanceof Player player) {
                playXpPickupSound(level, player);
            }
            if (amount > added) {
                level.addFreshEntity(new ExperienceOrb(level, orbPos.x(), orbPos.y(), orbPos.z(),
                        (int) XpHelper.liquidToExperience(amount - added)));
            }
            return true;
        }).orElse(false);
    }

    private int pickupItems(@Nullable Entity entity, Level level, BlockPos pos) {
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(radius()), e -> true);
        if (items.isEmpty()) {
            return COOLDOWN_TICKS;
        }
        Player player = entity instanceof Player p ? p : null;
        int cooldown = FULL_COOLDOWN_TICKS;
        for (ItemEntity itemEntity : items) {
            if (!itemEntity.isAlive() || itemEntity.pickupDelay == NEVER_PICKUP_DELAY
                    || !getFilterLogic().matchesFilter(itemEntity.getItem()) || canNotPickup(itemEntity, entity)) {
                continue;
            }
            if (tryToInsertItem(itemEntity, level, player)) {
                if (player != null) {
                    playItemPickupSound(level, player);
                }
                cooldown = COOLDOWN_TICKS;
            }
        }
        return cooldown;
    }

    private static boolean canNotPickup(Entity picked, @Nullable Entity entity) {
        CompoundTag data = picked.getPersistentData();
        return entity instanceof Player ? data.contains(PREVENT_REMOTE_MOVEMENT)
                : data.contains(PREVENT_REMOTE_MOVEMENT) && !data.contains(ALLOW_MACHINE_MOVEMENT);
    }

    private boolean tryToInsertItem(ItemEntity itemEntity, Level level, @Nullable Player player) {
        ItemStack original = itemEntity.getItem().copy();
        Item item = original.getItem();
        ItemStack stack = original;

        StorageTarget target = networkCache.get(level, upgrade);
        if (target != null) {
            stack = target.insert(stack, false, player);
        }
        if (!stack.isEmpty()) {
            IItemHandlerSimpleInserter inventory = storageWrapper.getInventoryForUpgradeProcessing();
            if (inventory.insertItem(stack, true).getCount() != stack.getCount()) {
                stack = inventory.insertItem(stack, false);
            }
        }

        int picked = original.getCount() - stack.getCount();
        if (picked <= 0) {
            return false;
        }
        itemEntity.setItem(stack);
        if (player != null) {
            EventHooks.fireItemPickupPost(itemEntity, player, original);
            player.awardStat(Stats.ITEM_PICKED_UP.get(item), picked);
        }
        if (stack.isEmpty()) {
            itemEntity.discard();
        }
        return true;
    }

    private static void playItemPickupSound(Level level, Player player) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS,
                0.2F, (level.random.nextFloat() - level.random.nextFloat()) * 1.4F + 2.0F);
    }

    private static void playXpPickupSound(Level level, Player player) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.1F, (level.random.nextFloat() - level.random.nextFloat()) * 0.35F + 0.9F);
    }
}
