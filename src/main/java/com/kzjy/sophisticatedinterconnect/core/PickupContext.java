package com.kzjy.sophisticatedinterconnect.core;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import javax.annotation.Nullable;
import java.util.ArrayDeque;

public final class PickupContext {
    private static final ThreadLocal<ArrayDeque<EntityItemPickupEvent>> EVENTS = new ThreadLocal<>();
    private static final ThreadLocal<ItemEntity> MAGNET = new ThreadLocal<>();

    private PickupContext() {}

    public static void push(EntityItemPickupEvent event) {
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
        return events == null ? null : events.peek().getEntity();
    }

    public static boolean blocked() {
        var events = EVENTS.get();
        if (events == null) {
            return false;
        }
        var event = events.peek();
        var item = event.getItem();
        return event.isCanceled() || event.getResult() == net.minecraftforge.eventbus.api.Event.Result.DENY || item == MAGNET.get()
                || item.target != null && !item.target.equals(event.getEntity().getUUID());
    }

    /** 磁吸触发预事件时，精妙背包也会调用拾取升级，避免在事件结束前写入。 */
    public static boolean allowMagnet(ItemEntity item, Player player) {
        var previous = MAGNET.get();
        MAGNET.set(item);
        try {
            return ForgeEventFactory.onItemPickup(item, player) == 0;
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
