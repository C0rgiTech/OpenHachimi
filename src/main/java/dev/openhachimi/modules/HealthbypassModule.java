/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.scores.DisplaySlot;

public class HealthbypassModule
extends Module {
    private static final Map<String, Integer> HEALTHS = new ConcurrentHashMap<String, Integer>();
    private static final Set<String> HEALTH_OBJECTIVES = ConcurrentHashMap.newKeySet();
    private Object lastLevelRef;

    public HealthbypassModule() {
        super("HealthBypass", Category.MISC);
        this.subscribeIncoming(this::hIncomingPacket);
        this.subscribeTick(this::hTick);
    }

    @Override
    public void onDisable() {
        HEALTHS.clear();
        HEALTH_OBJECTIVES.clear();
        this.lastLevelRef = null;
    }

    private void hTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null || mc.player == null) {
            return;
        }
        if (this.lastLevelRef != mc.level) {
            HEALTHS.clear();
            HEALTH_OBJECTIVES.clear();
            this.lastLevelRef = mc.level;
        }
        for (AbstractClientPlayer player : mc.level.players()) {
            Integer score;
            String name;
            if (player == null || player == mc.player || player.getGameProfile() == null || (name = player.getGameProfile().name()) == null || name.isEmpty() || (score = HEALTHS.get(name)) == null) continue;
            float tracked = HealthbypassModule.getTrackedHealth((LivingEntity)player);
            player.setHealth(Math.max(1.0f, tracked));
        }
    }

    private boolean hIncomingPacket(Packet<?> packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null || mc.player == null || mc.player.getGameProfile() == null) {
            return false;
        }
        if (packet instanceof ClientboundSetDisplayObjectivePacket) {
            ClientboundSetDisplayObjectivePacket objPacket = (ClientboundSetDisplayObjectivePacket)packet;
            String obj = objPacket.getObjectiveName();
            if (objPacket.getSlot() == DisplaySlot.SIDEBAR && obj != null && !obj.isEmpty()) {
                HEALTH_OBJECTIVES.add(obj);
            }
            return false;
        }
        if (packet instanceof ClientboundSetScorePacket) {
            ClientboundSetScorePacket scorePacket = (ClientboundSetScorePacket)packet;
            String objective = scorePacket.objectiveName();
            if (!HealthbypassModule.isHealthObjective(objective)) {
                return false;
            }
            String owner = scorePacket.owner();
            if (owner == null || owner.isEmpty()) {
                return false;
            }
            if (owner.equals(mc.player.getGameProfile().name())) {
                return false;
            }
            HEALTHS.put(owner, scorePacket.score());
        }
        return false;
    }

    public static float getTrackedHealth(LivingEntity entity) {
        if (!(entity instanceof AbstractClientPlayer)) {
            return entity.getHealth();
        }
        AbstractClientPlayer player = (AbstractClientPlayer)entity;
        if (player.getGameProfile() == null) {
            return entity.getHealth();
        }
        String name = player.getGameProfile().name();
        if (name == null || name.isEmpty()) {
            return entity.getHealth();
        }
        Integer score = HEALTHS.get(name);
        if (score == null) {
            return entity.getHealth();
        }
        float max = Math.max(1.0f, entity.getMaxHealth());
        float v = score.floatValue();
        if (v > max + 0.5f && v <= max * 2.0f + 0.5f) {
            v *= 0.5f;
        }
        if (v < 0.0f) {
            v = 0.0f;
        }
        return Math.min(v, max);
    }

    private static boolean isHealthObjective(String objectiveName) {
        if (objectiveName == null || objectiveName.isEmpty()) {
            return false;
        }
        if (HEALTH_OBJECTIVES.contains(objectiveName)) {
            return true;
        }
        if ("belowHealth".equals(objectiveName) || "health".equals(objectiveName)) {
            return true;
        }
        String n = objectiveName.toLowerCase(Locale.ROOT);
        return n.contains("health") || n.equals("hp") || n.contains("belowhealth");
    }
}

