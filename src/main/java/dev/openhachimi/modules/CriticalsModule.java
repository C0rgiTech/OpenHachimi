/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.KillauraModule;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.VelocityModule;
import dev.openhachimi.utils.player.PlayerPhaseContext;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

public class CriticalsModule
extends Module {
    private int state = 0;
    private int hitCount = 0;

    public CriticalsModule() {
        super("Criticals", Category.COMBAT);
        this.subscribeAttackEntity(this::hAttackEntity);
        this.subscribePlayerTick(this::hPlayerTick);
    }

    @Override
    public void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && this.state == 1) {
            mc.player.setSprinting(true);
        }
        this.state = 0;
        this.hitCount = 0;
    }

    private void hPlayerTick(PlayerPhaseContext event) {
        if (event.phase != PlayerPhaseContext.Phase.START) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (this.state == 0) {
            if (KillauraModule.INSTANCE != null && KillauraModule.INSTANCE.enabled && KillauraModule.INSTANCE.attacks > 0 && !mc.player.onGround() && mc.player.fallDistance > 0.0 && mc.player.isSprinting()) {
                if (VelocityModule.INSTANCE != null && VelocityModule.INSTANCE.enabled && (VelocityModule.delay || VelocityModule.jump)) {
                    return;
                }
                mc.player.setSprinting(false);
                this.state = 1;
                this.hitCount = 0;
            }
        } else if (KillauraModule.INSTANCE == null || !KillauraModule.INSTANCE.enabled || KillauraModule.INSTANCE.attacks == 0 && KillauraModule.currentTarget == null) {
            if (VelocityModule.INSTANCE == null || !VelocityModule.INSTANCE.enabled || !VelocityModule.delay && !VelocityModule.jump) {
                mc.player.setSprinting(true);
            }
            this.state = 0;
        }
    }

    private void hAttackEntity(AttackEntityEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || event.getEntity() != mc.player) {
            return;
        }
        if (this.state == 1) {
            ++this.hitCount;
            if (this.hitCount >= 3) {
                mc.player.setSprinting(true);
                this.state = 0;
            }
        }
    }
}

