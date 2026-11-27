/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.event.EventRegistrar;
import dev.openhachimi.modules.AntibotModule;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.FriendModule;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ScaffoldModule;
import dev.openhachimi.modules.TeamsModule;
import dev.openhachimi.modules.VelocityModule;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ListSetting;
import dev.openhachimi.settings.ModeSetting;
import dev.openhachimi.settings.NumberSetting;
import dev.openhachimi.utils.MSTimer;
import dev.openhachimi.utils.player.PlayerPhaseContext;
import dev.openhachimi.utils.player.RaytraceUtil2;
import dev.openhachimi.utils.rotation.Rotation;
import dev.openhachimi.utils.rotation.RotationUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class KillauraModule
extends Module {
    public static KillauraModule INSTANCE;
    public static boolean hasTargetRotation;
    public static float targetYaw;
    public static float targetPitch;
    public static Entity currentTarget;
    public static List<Entity> targets;
    private final BooleanSetting players = new BooleanSetting("Players", true);
    private final BooleanSetting mobs = new BooleanSetting("Mobs", false);
    private final BooleanSetting animals = new BooleanSetting("Animals", false);
    private final BooleanSetting villagers = new BooleanSetting("Villagers", false);
    private final BooleanSetting hitSel = new BooleanSetting("Hit select", true);
    private final ListSetting cps = new ListSetting("CPS", 12, 1, 20);
    private final NumberSetting aimRange = new NumberSetting("Aim range", 4.0f, 0.01f, 6.0f);
    private final ListSetting fov = new ListSetting("FOV", 180, 0, 360);
    private final ListSetting rotationSpeed = new ListSetting("Rotation speed", 180, 0, 180);
    private final ModeSetting mode = new ModeSetting("Mode", new String[]{"Single", "Switch"}, "Single");
    private final ListSetting switchDelay = new ListSetting("Switch delay", 100, 0, 500);
    private final ModeSetting priority = new ModeSetting("Priority", new String[]{"Health", "FoV", "Range", "None"}, "Range");
    private final MSTimer switchTimer = new MSTimer();
    private int targetNumber;
    private long lastAttackTime;
    public int attacks;

    public KillauraModule() {
        super("KillAura", Category.COMBAT);
        this.subscribePlayerTick(this::hPlayerTick);
        this.subscribeRender2D(this::hRender2D);
        this.subscribeTick(this::hTick);
        INSTANCE = this;
        this.values.add(this.players);
        this.values.add(this.mobs);
        this.values.add(this.animals);
        this.values.add(this.villagers);
        this.values.add(this.hitSel);
        this.values.add(this.cps);
        this.values.add(this.aimRange);
        this.values.add(this.fov);
        this.values.add(this.rotationSpeed);
        this.values.add(this.mode);
        this.values.add(this.switchDelay);
        this.values.add(this.priority);
    }

    static {
        hasTargetRotation = false;
        targetYaw = 0.0f;
        targetPitch = 0.0f;
    }

    @Override
    public void onDisable() {
        targets = null;
        currentTarget = null;
        this.attacks = 0;
        hasTargetRotation = false;
        super.onDisable();
    }

    private void hTick() {
        Entity target;
        final Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (ScaffoldModule.INSTANCE != null && ScaffoldModule.INSTANCE.enabled) {
            hasTargetRotation = false;
            currentTarget = null;
            targets = new ArrayList<Entity>();
            return;
        }
        targets = new ArrayList<Entity>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            boolean b;
            if (entity == mc.player || !(entity instanceof LivingEntity) || !this.isValidTarget(entity) || !(b = RotationUtil.getDistance(entity) <= (double)((Float)this.aimRange.get()).floatValue() && Math.abs(Mth.wrapDegrees((float)(mc.player.getYRot() - RotationUtil.calculate(entity).getYaw()))) <= (float)((Integer)this.fov.get()).intValue())) continue;
            targets.add(entity);
        }
        if (this.priority.isMode("Range")) {
            targets.sort(new Comparator<Entity>(){

                @Override
                public int compare(Entity o1, Entity o2) {
                    return Double.compare(o1.distanceTo((Entity)mc.player), o2.distanceTo((Entity)mc.player));
                }
            });
        } else if (this.priority.isMode("FoV")) {
            targets.sort(new Comparator<Entity>(){

                @Override
                public int compare(Entity o1, Entity o2) {
                    double fov1 = Math.abs(Mth.wrapDegrees((float)(mc.player.getYRot() - RotationUtil.calculate(o1).getYaw())));
                    double fov2 = Math.abs(Mth.wrapDegrees((float)(mc.player.getYRot() - RotationUtil.calculate(o2).getYaw())));
                    return Double.compare(fov1, fov2);
                }
            });
        } else if (this.priority.isMode("Health")) {
            targets.sort(new Comparator<Entity>(){

                @Override
                public int compare(Entity o1, Entity o2) {
                    double h1 = o1 instanceof LivingEntity ? (double)((LivingEntity)o1).getHealth() : 0.0;
                    double h2 = o2 instanceof LivingEntity ? (double)((LivingEntity)o2).getHealth() : 0.0;
                    return Double.compare(h1, h2);
                }
            });
        }
        if (targets.isEmpty()) {
            hasTargetRotation = false;
            currentTarget = null;
            return;
        }
        String currentMode = (String)this.mode.get();
        if ("Single".equals(currentMode)) {
            this.targetNumber = 0;
        } else if ("Switch".equals(currentMode) && this.switchTimer.delay(((Integer)this.switchDelay.get()).intValue())) {
            this.switchTimer.reset();
            if (++this.targetNumber >= targets.size()) {
                this.targetNumber = 0;
            }
        }
        if (this.targetNumber >= targets.size()) {
            this.targetNumber = 0;
        }
        currentTarget = target = targets.get(this.targetNumber);
        if (VelocityModule.INSTANCE != null && VelocityModule.INSTANCE.enabled && VelocityModule.jump) {
            hasTargetRotation = false;
        } else {
            Rotation calculated = RotationUtil.calculate(target);
            Rotation smoothed = RotationUtil.smooth(calculated, ((Integer)this.rotationSpeed.get()).floatValue());
            targetYaw = smoothed.getYaw();
            targetPitch = smoothed.getPitch();
            hasTargetRotation = true;
        }
        if (((Boolean)this.hitSel.get()).booleanValue()) {
            long delay;
            long time;
            LivingEntity living;
            EntityHitResult entityHitResult;
            Entity entity;
            HitResult hitResult;
            Rotation rot = new Rotation(mc.player.getYRot(), mc.player.getXRot());
            if (hasTargetRotation) {
                rot = new Rotation(targetYaw, targetPitch);
            }
            if ((hitResult = RaytraceUtil2.rayCast(rot, 3.0)) instanceof EntityHitResult && (entity = (entityHitResult = (EntityHitResult)hitResult).getEntity()) instanceof LivingEntity && this.isValidTarget((Entity)(living = (LivingEntity)entity)) && (time = System.currentTimeMillis()) - this.lastAttackTime >= (delay = (long)(1000.0 / Math.max(0.01, ThreadLocalRandom.current().nextGaussian(((Integer)this.cps.get()).intValue(), 5.0)))) && (living.hurtTime <= 1 || mc.player.hurtTime >= 6)) {
                ++this.attacks;
                this.lastAttackTime = time;
            }
        }
    }

    private void hRender2D(GuiGraphics g, float partialTick) {
        long delay;
        long time;
        Minecraft mc = Minecraft.getInstance();
        if (targets != null && !targets.isEmpty() && !((Boolean)this.hitSel.get()).booleanValue() && (time = System.currentTimeMillis()) - this.lastAttackTime >= (delay = (long)(1000.0 / Math.max(0.01, ThreadLocalRandom.current().nextGaussian(((Integer)this.cps.get()).intValue(), 5.0))))) {
            ++this.attacks;
            this.lastAttackTime = time;
        }
    }

    public boolean isValidTarget(Entity entity) {
        if (!(entity instanceof LivingEntity)) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (entity == mc.player) {
            return false;
        }
        if (AntibotModule.isBot(entity)) {
            return false;
        }
        if (TeamsModule.isSameTeam(entity)) {
            return false;
        }
        if (FriendModule.isFriend(entity)) {
            return false;
        }
        if (entity instanceof Player) {
            return (Boolean)this.players.get();
        }
        if (entity instanceof Monster) {
            return (Boolean)this.mobs.get();
        }
        if (entity instanceof Animal) {
            return (Boolean)this.animals.get();
        }
        if (entity instanceof Villager) {
            return (Boolean)this.villagers.get();
        }
        return (Boolean)this.mobs.get();
    }

    private void hPlayerTick(PlayerPhaseContext event) {
        if (event.phase != PlayerPhaseContext.Phase.START) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        while (this.attacks > 0) {
            Entity hit;
            HitResult hitResult;
            --this.attacks;
            if (mc.player.isUsingItem()) {
                return;
            }
            Rotation rot = new Rotation(mc.player.getYRot(), mc.player.getXRot());
            if (hasTargetRotation) {
                rot = new Rotation(targetYaw, targetPitch);
            }
            if ((hitResult = RaytraceUtil2.rayCast(rot, 3.0)) instanceof EntityHitResult && (hit = ((EntityHitResult)hitResult).getEntity()) != null && this.isValidTarget(hit)) {
                mc.player.setSprinting(EventRegistrar.lastSprint && mc.player.isSprinting());
                mc.gameMode.attack((Player)mc.player, hit);
            }
            mc.player.swing(InteractionHand.MAIN_HAND);
            mc.player.resetAttackStrengthTicker();
        }
    }
}

