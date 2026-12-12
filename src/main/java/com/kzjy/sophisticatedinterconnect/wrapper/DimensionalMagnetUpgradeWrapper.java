package com.kzjy.sophisticatedinterconnect.wrapper;

import com.kzjy.sophisticatedinterconnect.core.NetworkCache;
import com.kzjy.sophisticatedinterconnect.item.DimensionalPickupUpgradeItem;
import com.kzjy.sophisticatedinterconnect.core.PickupContext;
import net.minecraft.core.BlockPos;
import com.kzjy.sophisticatedinterconnect.mixin.MagnetAccess;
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
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fluids.capability.IFluidHandler;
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
    private static final int BATCH = 64;
    private int itemCursor;
    private int xpCursor;
    private static final int COOLDOWN_TICKS = 10;
    private static final int FULL_COOLDOWN_TICKS = 40;

    private final NetworkCache networkCache = new NetworkCache();

    public DimensionalMagnetUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Override
    public void tick(@Nullable Entity entity, Level level, BlockPos pos) {
        if (level.isClientSide || isInCooldown(level) || entity instanceof Player p && p.isSpectator()) {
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
        if (PickupContext.blocked() || !shouldPickupItems() || !getFilterLogic().matchesFilter(stack)) {
            return stack;
        }
        // 玩家接触拾取时优先交给匹配的次元拾取升级，不依赖两个升级的槽位顺序。
        for (var pickup : storageWrapper.getUpgradeHandler().getTypeWrappers(DimensionalPickupUpgradeItem.TYPE)) {
            if (pickup.isEnabled() && pickup.getFilterLogic().matchesFilter(stack)
                    && com.kzjy.sophisticatedinterconnect.core.StorageLinks.endpoint(pickup.getUpgradeStack()) != null) {
                return stack;
            }
        }
        ItemStack left = networkCache.insert(level, upgrade, PickupContext.current(), stack, simulate);
        return left.isEmpty() ? left : storageWrapper.getInventoryForUpgradeProcessing().insertItem(left, simulate);
    }

    private int radius() {
        return upgradeItem.getRadius();
    }

    private boolean canFillStorageWithXp() {
        int unit = XpHelper.experienceToLiquid(1);
        return storageWrapper.getFluidHandler().map(handler -> handler.fill(ModFluids.EXPERIENCE_TAG, unit,
                ModFluids.XP_STILL.get(), IFluidHandler.FluidAction.SIMULATE) == unit).orElse(false);
    }

    private int pickupXpOrbs(@Nullable Entity entity, Level level, BlockPos pos) {
        var orbs = level.getEntitiesOfClass(ExperienceOrb.class, new AABB(pos).inflate(radius()),
                orb -> orb.isAlive() && orb.getValue() > 0);
        int limit = Math.min(BATCH, orbs.size());
        for (int i = 0; i < limit; i++) {
            xpCursor %= orbs.size();
            ExperienceOrb orb = orbs.get(xpCursor++);
            if (((MagnetAccess) this).sophisticatedinterconnect$blocked(orb, entity)) {
                continue;
            }
            if (!tryToFillTank(orb, entity, level)) {
                return FULL_COOLDOWN_TICKS;
            }
        }
        return COOLDOWN_TICKS;
    }

    private boolean tryToFillTank(ExperienceOrb orb, @Nullable Entity entity, Level level) {
        int unit = XpHelper.experienceToLiquid(1);
        long total = (long) orb.getValue() * orb.count;
        int request = (int) Math.min(total, Integer.MAX_VALUE / unit) * unit;
        return storageWrapper.getFluidHandler().map(handler -> {
            int capacity = handler.fill(ModFluids.EXPERIENCE_TAG, request, ModFluids.XP_STILL.get(),
                    IFluidHandler.FluidAction.SIMULATE);
            int whole = capacity - capacity % unit;
            if (whole == 0) {
                return false;
            }
            int added = handler.fill(ModFluids.EXPERIENCE_TAG, whole, ModFluids.XP_STILL.get(),
                    IFluidHandler.FluidAction.EXECUTE);
            if (added <= 0) {
                return false;
            }
            // 保留未吸收的完整份数，多余的零头单独留在原处。
            long left = total - added / unit;
            int remainder = (int) (left % orb.getValue());
            orb.count = (int) (left / orb.getValue());
            if (orb.count == 0) {
                if (remainder == 0) {
                    orb.discard();
                } else {
                    orb.count = 1;
                    orb.value = remainder;
                }
            } else if (remainder > 0) {
                level.addFreshEntity(new ExperienceOrb(level, orb.getX(), orb.getY(), orb.getZ(), remainder));
            }
            if (entity instanceof Player player) {
                playXpPickupSound(level, player);
            }
            return true;
        }).orElse(false);
    }

    private int pickupItems(@Nullable Entity entity, Level level, BlockPos pos) {
        Player player = entity instanceof Player p ? p : null;
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(radius()),
                item -> item.isAlive() && !item.hasPickUpDelay()
                        && (item.target == null || player != null && item.target.equals(player.getUUID())));
        if (items.isEmpty()) {
            return COOLDOWN_TICKS;
        }
        int limit = Math.min(BATCH, items.size());
        int cooldown = items.size() > BATCH ? COOLDOWN_TICKS : FULL_COOLDOWN_TICKS;
        for (int i = 0; i < limit; i++) {
            itemCursor %= items.size();
            ItemEntity item = items.get(itemCursor++);
            if (!item.isAlive() || !getFilterLogic().matchesFilter(item.getItem())
                    || ((MagnetAccess) this).sophisticatedinterconnect$blocked(item, entity)) {
                continue;
            }
            if (player != null && !PickupContext.allowMagnet(item, player)) {
                continue;
            }
            if (item.isAlive() && !item.getItem().isEmpty() && !item.hasPickUpDelay()
                    && (item.target == null || player != null && item.target.equals(player.getUUID()))
                    && getFilterLogic().matchesFilter(item.getItem()) && tryToInsertItem(item, level, player)) {
                if (player != null) {
                    playItemPickupSound(level, player);
                }
                cooldown = COOLDOWN_TICKS;
            }
        }
        return cooldown;
    }

    private boolean tryToInsertItem(ItemEntity itemEntity, Level level, @Nullable Player player) {
        ItemStack original = itemEntity.getItem().copy();
        Item item = original.getItem();
        ItemStack stack = networkCache.insert(level, upgrade, player, original.copy(), false);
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
            ForgeEventFactory.firePlayerItemPickupEvent(player, itemEntity, original.copyWithCount(picked));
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
