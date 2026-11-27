/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ListSetting;
import dev.openhachimi.utils.player.PlayerPhaseContext;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class JumpresetModule
extends Module {
    private final ListSetting chance = new ListSetting("Chance", 40, 0, 100);
    private final ListSetting accuracyMin = new ListSetting("Accuracy Min", 40, 0, 100);
    private final ListSetting accuracyMax = new ListSetting("Accuracy Max", 60, 0, 100);
    private final BooleanSetting onlyWhenTargeting = new BooleanSetting("Only when targeting", false);
    private final BooleanSetting waterCheck = new BooleanSetting("Water check", false);
    private final Random random = new Random();
    private double motionX;
    private double motionY;
    private double motionZ;
    private boolean waitingForReset;
    private boolean shouldJump;
    private boolean jumping;

    public JumpresetModule() {
        super("JumpReset", Category.COMBAT);
        this.subscribeIncoming(this::hIncomingPacket);
        this.subscribePlayerTick(this::hPlayerTick);
        this.subscribePreTick(this::hPreTick);
        this.values.add(this.chance);
        this.values.add(this.accuracyMin);
        this.values.add(this.accuracyMax);
        this.values.add(this.onlyWhenTargeting);
        this.values.add(this.waterCheck);
    }

    @Override
    public void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (this.jumping && mc.player != null) {
            mc.options.keyJump.setDown(false);
        }
        this.jumping = false;
        this.shouldJump = false;
        this.waitingForReset = false;
        this.motionX = 0.0;
        this.motionY = 0.0;
        this.motionZ = 0.0;
    }

    private void hPreTick() {
        if (!this.waitingForReset) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            this.waitingForReset = false;
            return;
        }
        double posX = JumpresetModule.roundToScale(mc.player.getDeltaMovement().x);
        double posY = JumpresetModule.roundToScale(mc.player.getDeltaMovement().y);
        double posZ = JumpresetModule.roundToScale(mc.player.getDeltaMovement().z);
        double expectedX = JumpresetModule.roundToScale(this.motionX);
        double expectedY = JumpresetModule.roundToScale(this.motionY);
        double expectedZ = JumpresetModule.roundToScale(this.motionZ);
        if (posX == expectedX && posY == expectedY && posZ == expectedZ) {
            this.motionX = 0.0;
            this.motionY = 0.0;
            this.motionZ = 0.0;
            this.waitingForReset = false;
            if (!mc.options.keyJump.isDown()) {
                this.shouldJump = true;
            }
        }
    }

    private void hPlayerTick(PlayerPhaseContext event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.player != mc.player) {
            return;
        }
        if (event.phase == PlayerPhaseContext.Phase.START) {
            if (!this.shouldJump) {
                return;
            }
            double accuracy = (double)((Integer)this.accuracyMin.get()).intValue() + ((double)((Integer)this.accuracyMax.get()).intValue() - (double)((Integer)this.accuracyMin.get()).intValue()) * this.random.nextDouble();
            float roll = this.random.nextInt(100);
            if ((double)roll < 100.0 - accuracy) {
                return;
            }
            mc.options.keyJump.setDown(true);
            this.jumping = true;
            this.shouldJump = false;
        } else if (event.phase == PlayerPhaseContext.Phase.END && this.jumping) {
            mc.options.keyJump.setDown(false);
            this.jumping = false;
        }
    }

    private boolean shouldReduce(Minecraft mc) {
        if (this.jumping) {
            return false;
        }
        if (mc.player.hasEffect(MobEffects.JUMP_BOOST)) {
            return false;
        }
        if (((Boolean)this.waterCheck.get()).booleanValue() && mc.player.isInWater()) {
            return false;
        }
        if (!(!((Boolean)this.onlyWhenTargeting.get()).booleanValue() || mc.crosshairPickEntity instanceof LivingEntity && (double)mc.crosshairPickEntity.distanceTo((Entity)mc.player) <= 5.0)) {
            return false;
        }
        int roll = this.random.nextInt(100);
        return (double)roll >= 100.0 - (double)((Integer)this.chance.get()).intValue();
    }

    private boolean hIncomingPacket(Packet<?> packet) {
        boolean unsuitableVelocity;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return false;
        }
        if (!(packet instanceof ClientboundSetEntityMotionPacket)) {
            return false;
        }
        ClientboundSetEntityMotionPacket velocityPacket = (ClientboundSetEntityMotionPacket)packet;
        if (velocityPacket.getId() != mc.player.getId()) {
            return false;
        }
        double motionX = velocityPacket.getMovement().x / 8000.0;
        double motionY = velocityPacket.getMovement().y / 8000.0;
        double motionZ = velocityPacket.getMovement().z / 8000.0;
        boolean bl = unsuitableVelocity = motionX == 0.0 && motionZ == 0.0 || motionY < 0.0;
        if (!unsuitableVelocity && this.shouldReduce(mc)) {
            this.motionX = motionX;
            this.motionY = motionY;
            this.motionZ = motionZ;
            this.waitingForReset = true;
        }
        return false;
    }

    private static double roundToScale(double value) {
        return (double)Math.round(value * 1000.0) / 1000.0;
    }
}

