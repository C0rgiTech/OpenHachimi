/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import com.google.gson.JsonObject;
import dev.openhachimi.event.ModuleEventBus;
import dev.openhachimi.hud.Notifications;
import dev.openhachimi.modules.Category;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.Setting;
import java.util.ArrayList;
import java.util.List;

public class Module {
    public String name;
    public boolean enabled;
    public boolean expanded;
    public float animOffset = 0.0f;
    public float animAlpha = 0.0f;
    public Category category;
    public int key;
    public boolean canBeEnabled = true;
    public static int skipTicks = 0;
    public final BooleanSetting invisible = new BooleanSetting("Hide in ArrayList", false);
    public List<Setting<?>> values = new ArrayList();

    public Module(String name, Category category) {
        this.name = name;
        this.category = category;
        this.enabled = false;
        this.expanded = false;
    }

    public void onEnable() {
    }

    public void onDisable() {
    }

    public void toggle() {
        if (!this.canBeEnabled) {
            if (this.enabled) {
                this.enabled = false;
                this.onDisable();
            }
            return;
        }
        this.enabled = !this.enabled;
        try {
            Notifications.showToggle(this.name, this.enabled);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        if (this.enabled) {
            this.onEnable();
        } else {
            this.onDisable();
        }
    }

    public void prepareSettings(JsonObject values) {
    }

    public boolean shouldRender2DWhenDisabled() {
        return false;
    }

    protected final void subscribeIncoming(ModuleEventBus.PacketHandler h) {
        ModuleEventBus.add(ModuleEventBus.INCOMING, this, h);
    }

    protected final void subscribeKeyPressed(ModuleEventBus.KeyHandler h) {
        ModuleEventBus.add(ModuleEventBus.KEY_PRESSED, this, h);
    }

    protected final void subscribeAttackSlowdown(ModuleEventBus.AttackSlowdownHandler h) {
        ModuleEventBus.add(ModuleEventBus.ATTACK_SLOWDOWN, this, h);
    }

    protected final void subscribeRender3D(ModuleEventBus.Render3DHandler h) {
        ModuleEventBus.add(ModuleEventBus.RENDER_3D, this, h);
    }

    protected final void subscribeRender2D(ModuleEventBus.Render2DHandler h) {
        ModuleEventBus.add(ModuleEventBus.RENDER_2D, this, h);
    }

    protected final void subscribeOutgoing(ModuleEventBus.PacketHandler h) {
        ModuleEventBus.add(ModuleEventBus.OUTGOING, this, h);
    }

    protected final void subscribeMovementInput(ModuleEventBus.MovementHandler h) {
        ModuleEventBus.add(ModuleEventBus.MOVEMENT_INPUT, this, h);
    }

    protected final void subscribeSlowdown(ModuleEventBus.SlowdownHandler h) {
        ModuleEventBus.add(ModuleEventBus.SLOWDOWN, this, h);
    }

    protected final void subscribePreTick(ModuleEventBus.TickHandler h) {
        ModuleEventBus.add(ModuleEventBus.PRE_TICK, this, h);
    }

    protected final void subscribeUseItem(ModuleEventBus.UseItemHandler h) {
        ModuleEventBus.add(ModuleEventBus.USE_ITEM, this, h);
    }

    protected final void subscribeAttackEntity(ModuleEventBus.AttackEntityHandler h) {
        ModuleEventBus.add(ModuleEventBus.ATTACK_ENTITY, this, h);
    }

    protected final void subscribeWorldChange(ModuleEventBus.WorldHandler h) {
        ModuleEventBus.add(ModuleEventBus.WORLD_CHANGE, this, h);
    }

    protected final void subscribeTick(ModuleEventBus.TickHandler h) {
        ModuleEventBus.add(ModuleEventBus.TICK, this, h);
    }

    protected final void subscribePlayerTick(ModuleEventBus.PlayerTickHandler h) {
        ModuleEventBus.add(ModuleEventBus.PLAYER_TICK, this, h);
    }
}

