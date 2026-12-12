package com.kzjy.sophisticatedinterconnect.core;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import org.jspecify.annotations.Nullable;
import java.util.ArrayDeque;

public final class PickupContext {
    private static final ThreadLocal<ArrayDeque<ItemEntityPickupEvent.Pre>> EVENTS = new ThreadLocal<>();
    private static final ThreadLocal<ItemEntity> MAGNET = new ThreadLocal<>();

    private PickupContext() {}

    public static void push(ItemEntityPickupEvent.Pre event) {
        var events = EVENTS.get();
        if (events == null) {
            events = new ArrayDeque<>();
            EVENTS.set(events);
        }
        events.push(event);
    }

    @Nullable
    public static Player current() {
        var events = EVENTS.get();
        return events == null ? null : events.peek().getPlayer();
    }

    public static boolean blocked() {
        var events = EVENTS.get();
        if (events == null) {
            return false;
        }
        var event = events.peek();
        var item = event.getItemEntity();
        return event.canPickup().isFalse() || item == MAGNET.get()
                || item.getTarget() != null && !item.getTarget().equals(event.getPlayer().getUUID());
    }

    /** 磁吸触发预事件时，精妙背包也会调用拾取升级，避免在事件结束前写入。 */
    public static boolean allowMagnet(ItemEntity item, Player player) {
        var previous = MAGNET.get();
        MAGNET.set(item);
        try {
            return !EventHooks.fireItemPickupPre(item, player).canPickup().isFalse();
        } finally {
            if (previous == null) {
                MAGNET.remove();
            } else {
                MAGNET.set(previous);
            }
        }
    }

    public static void pop() {
        var events = EVENTS.get();
        events.pop();
        if (events.isEmpty()) {
            EVENTS.remove();
        }
    }
}
