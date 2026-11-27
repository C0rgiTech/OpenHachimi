/*
 * Decompiled with CFR.
 */
package dev.openhachimi.event;

import dev.openhachimi.event.EventRegistrar;
import dev.openhachimi.modules.Module;
import dev.openhachimi.utils.player.PlayerPhaseContext;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.ClientInput;
import net.minecraft.network.protocol.Packet;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

public final class ModuleEventBus {
    public static final List<Entry<TickHandler>> PRE_TICK = new CopyOnWriteArrayList<Entry<TickHandler>>();
    public static final List<Entry<TickHandler>> TICK = new CopyOnWriteArrayList<Entry<TickHandler>>();
    public static final List<Entry<PlayerTickHandler>> PLAYER_TICK = new CopyOnWriteArrayList<Entry<PlayerTickHandler>>();
    public static final List<Entry<MovementHandler>> MOVEMENT_INPUT = new CopyOnWriteArrayList<Entry<MovementHandler>>();
    public static final List<Entry<Render3DHandler>> RENDER_3D = new CopyOnWriteArrayList<Entry<Render3DHandler>>();
    public static final List<Entry<Render2DHandler>> RENDER_2D = new CopyOnWriteArrayList<Entry<Render2DHandler>>();
    public static final List<Entry<PacketHandler>> INCOMING = new CopyOnWriteArrayList<Entry<PacketHandler>>();
    public static final List<Entry<PacketHandler>> OUTGOING = new CopyOnWriteArrayList<Entry<PacketHandler>>();
    public static final List<Entry<KeyHandler>> KEY_PRESSED = new CopyOnWriteArrayList<Entry<KeyHandler>>();
    public static final List<Entry<WorldHandler>> WORLD_CHANGE = new CopyOnWriteArrayList<Entry<WorldHandler>>();
    public static final List<Entry<AttackEntityHandler>> ATTACK_ENTITY = new CopyOnWriteArrayList<Entry<AttackEntityHandler>>();
    public static final List<Entry<SlowdownHandler>> SLOWDOWN = new CopyOnWriteArrayList<Entry<SlowdownHandler>>();
    public static final List<Entry<AttackSlowdownHandler>> ATTACK_SLOWDOWN = new CopyOnWriteArrayList<Entry<AttackSlowdownHandler>>();
    public static final List<Entry<UseItemHandler>> USE_ITEM = new CopyOnWriteArrayList<Entry<UseItemHandler>>();

    private ModuleEventBus() {
    }

    private static void append(StringBuilder sb, String label, List<? extends Entry<?>> list) {
        sb.append("  ").append(label).append(" (").append(list.size()).append(")");
        if (list.isEmpty()) {
            sb.append('\n');
            return;
        }
        sb.append(": ");
        for (int i = 0; i < list.size(); ++i) {
            if (i > 0) {
                sb.append(", ");
            }
            Entry<?> e = list.get(i);
            sb.append(e.owner == null ? "?" : e.owner.name);
        }
        sb.append('\n');
    }

    public static void clear() {
        PRE_TICK.clear();
        TICK.clear();
        PLAYER_TICK.clear();
        MOVEMENT_INPUT.clear();
        RENDER_3D.clear();
        RENDER_2D.clear();
        INCOMING.clear();
        OUTGOING.clear();
        KEY_PRESSED.clear();
        WORLD_CHANGE.clear();
        ATTACK_ENTITY.clear();
        SLOWDOWN.clear();
        ATTACK_SLOWDOWN.clear();
        USE_ITEM.clear();
    }

    public static <T> void add(List<Entry<T>> list, Module owner, T handler) {
        if (owner == null || handler == null) {
            return;
        }
        list.add(new Entry<T>(owner, handler));
    }

    public static String describe() {
        StringBuilder sb = new StringBuilder("Subscriptions\n");
        ModuleEventBus.append(sb, "PRE_TICK", PRE_TICK);
        ModuleEventBus.append(sb, "TICK", TICK);
        ModuleEventBus.append(sb, "PLAYER_TICK", PLAYER_TICK);
        ModuleEventBus.append(sb, "MOVEMENT_INPUT", MOVEMENT_INPUT);
        ModuleEventBus.append(sb, "RENDER_3D", RENDER_3D);
        ModuleEventBus.append(sb, "RENDER_2D", RENDER_2D);
        ModuleEventBus.append(sb, "INCOMING", INCOMING);
        ModuleEventBus.append(sb, "OUTGOING", OUTGOING);
        ModuleEventBus.append(sb, "KEY_PRESSED", KEY_PRESSED);
        ModuleEventBus.append(sb, "WORLD_CHANGE", WORLD_CHANGE);
        ModuleEventBus.append(sb, "ATTACK_ENTITY", ATTACK_ENTITY);
        ModuleEventBus.append(sb, "SLOWDOWN", SLOWDOWN);
        ModuleEventBus.append(sb, "ATTACK_SLOWDOWN", ATTACK_SLOWDOWN);
        ModuleEventBus.append(sb, "USE_ITEM", USE_ITEM);
        return sb.toString();
    }

    public static final class Entry<T> {
        public final Module owner;
        public final T handler;

        Entry(Module owner, T handler) {
            this.owner = owner;
            this.handler = handler;
        }
    }

    public static interface UseItemHandler {
        public void onEvent(EventRegistrar.UseItemEvent var1);
    }

    public static interface AttackSlowdownHandler {
        public void onEvent(EventRegistrar.AttackSlowdownEvent var1);
    }

    public static interface SlowdownHandler {
        public void onEvent(EventRegistrar.SlowdownEvent var1);
    }

    public static interface AttackEntityHandler {
        public void onEvent(AttackEntityEvent var1);
    }

    public static interface WorldHandler {
        public void onEvent();
    }

    public static interface KeyHandler {
        public void onEvent(int var1);
    }

    public static interface PacketHandler {
        public boolean onEvent(Packet<?> var1);
    }

    public static interface Render2DHandler {
        public void onEvent(GuiGraphics var1, float var2);
    }

    public static interface Render3DHandler {
        public void onEvent();
    }

    public static interface MovementHandler {
        public void onEvent(ClientInput var1);
    }

    public static interface PlayerTickHandler {
        public void onEvent(PlayerPhaseContext var1);
    }

    public static interface TickHandler {
        public void onEvent();
    }
}

