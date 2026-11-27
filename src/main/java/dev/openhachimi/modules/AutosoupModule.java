/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ListSetting;
import dev.openhachimi.settings.NumberSetting;
import dev.openhachimi.utils.rotation.Rotation;
import dev.openhachimi.utils.rotation.RotationManager;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec2;

public class AutosoupModule
extends Module {
    public static boolean SPRINT_LOCK = false;
    public static boolean hasTargetRotation;
    public static float targetYaw;
    public static float targetPitch;
    private static final int MAIN_SLOT_START = 9;
    private static final int MAIN_SLOT_END = 35;
    private static final int PLAYER_INVENTORY_CONTAINER = 0;
    private static Field moveVectorField;
    private final NumberSetting eatDelay = new NumberSetting("Eat Delay", 0.0f, 0.0f, 10.0f);
    private final NumberSetting switchDelay = new NumberSetting("Switch Delay", 0.0f, 0.0f, 10.0f);
    private final NumberSetting returnDelay = new NumberSetting("Return Delay", 0.0f, 0.0f, 10.0f);
    private final NumberSetting health = new NumberSetting("Health", 14.0f, 1.0f, 20.0f);
    private final BooleanSetting restock = new BooleanSetting("Restock", true);
    private final ListSetting restockStartDelay = new ListSetting("Restock Delay", 150, 0, 3000);
    private final BooleanSetting restockMove = new BooleanSetting("Allow Move", false);
    private final BooleanSetting allowRotation = new BooleanSetting("Allow Rotation", true);
    private boolean eating;
    private int currentDelay;
    private int previousSlot;
    private boolean needReturn;
    private float healthBefore;
    private boolean restocking;
    private boolean restockFinishing;
    private int restockDelay;
    private long restockWait;
    private boolean rotationHeld;

    public AutosoupModule() {
        super("AutoSoup", Category.MISC);
        this.subscribeMovementInput(this::hMovementInput);
        this.subscribePreTick(this::hPreTick);
        this.subscribeTick(this::hTick);
        this.subscribeWorldChange(this::hWorldChange);
        Supplier<Boolean> restockVisible = new Supplier<Boolean>(){

            @Override
            public Boolean get() {
                return (Boolean)AutosoupModule.this.restock.get();
            }
        };
        this.restockStartDelay.setVisible(restockVisible);
        this.restockMove.setVisible(restockVisible);
        this.allowRotation.setVisible(restockVisible);
        this.values.add(this.eatDelay);
        this.values.add(this.switchDelay);
        this.values.add(this.returnDelay);
        this.values.add(this.health);
        this.values.add(this.restock);
        this.values.add(this.restockStartDelay);
        this.values.add(this.restockMove);
        this.values.add(this.allowRotation);
    }

    @Override
    public void onEnable() {
        this.eating = false;
        this.currentDelay = 0;
        this.needReturn = false;
        this.previousSlot = 0;
        this.restocking = false;
        this.restockFinishing = false;
        this.restockDelay = 0;
        SPRINT_LOCK = false;
        this.dropRotationHold();
    }

    @Override
    public void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && this.eating) {
            mc.options.keyUse.setDown(false);
        }
        this.eating = false;
        this.currentDelay = 0;
        this.needReturn = false;
        this.restocking = false;
        this.restockFinishing = false;
        this.restockDelay = 0;
        SPRINT_LOCK = false;
        this.dropRotationHold();
    }

    private void hTick() {
        if (!SPRINT_LOCK) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        mc.options.keySprint.setDown(false);
        if (mc.player != null) {
            mc.player.setSprinting(false);
        }
    }

    private void hPreTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            this.dropRotationHold();
            return;
        }
        if (((Boolean)this.restock.get()).booleanValue()) {
            this.tickRestock(mc, player);
        } else {
            this.restocking = false;
            this.restockFinishing = false;
            this.restockDelay = 0;
        }
        if (this.rotationHeld && (!this.restockActive() || this.playerMoving(mc))) {
            this.releaseRotationForMovement();
        }
        if (this.restockActive() && !((Boolean)this.allowRotation.get()).booleanValue() && !this.rotationHeld) {
            this.beginRotationHold(player);
        }
        if (SPRINT_LOCK) {
            player.setSprinting(false);
        }
        if (this.currentDelay > 0) {
            --this.currentDelay;
            return;
        }
        if (this.eating) {
            ItemStack stack = player.getMainHandItem();
            if (stack.isEmpty() || stack.getItem() != Items.MUSHROOM_STEW) {
                mc.options.keyUse.setDown(false);
                this.needReturn = true;
                this.eating = false;
                this.currentDelay = (int)((Float)this.returnDelay.get()).floatValue();
            } else if (player.getHealth() > this.healthBefore) {
                mc.options.keyUse.setDown(false);
                this.needReturn = true;
                this.eating = false;
                this.currentDelay = (int)((Float)this.returnDelay.get()).floatValue();
            }
            return;
        }
        if (this.needReturn) {
            player.getInventory().setSelectedSlot(this.previousSlot);
            this.needReturn = false;
            this.currentDelay = (int)((Float)this.returnDelay.get()).floatValue();
            return;
        }
        if (player.getHealth() >= ((Float)this.health.get()).floatValue()) {
            return;
        }
        if (mc.screen != null || !player.isAlive()) {
            return;
        }
        int hotbarIndex = this.findHotbarMushroomStew(player);
        if (hotbarIndex == -1) {
            return;
        }
        if (player.getInventory().getSelectedSlot() != hotbarIndex) {
            this.previousSlot = player.getInventory().getSelectedSlot();
            player.getInventory().setSelectedSlot(hotbarIndex);
            this.currentDelay = (int)((Float)this.switchDelay.get()).floatValue();
        } else {
            this.healthBefore = player.getHealth();
            mc.options.keyUse.setDown(true);
            this.eating = true;
            this.currentDelay = (int)((Float)this.eatDelay.get()).floatValue();
        }
    }

    private static Input withJump(Input keys, boolean jump) {
        return new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), jump, keys.shift(), keys.sprint());
    }

    public static boolean ownsInteractionKeys() {
        AutosoupModule self = ModuleManager.getModule(AutosoupModule.class);
        return self != null && self.enabled && (self.eating || self.rotationHeld);
    }

    private void hWorldChange() {
        this.onDisable();
    }

    private static Field moveVectorField() {
        if (moveVectorField == null) {
            try {
                Field field = ClientInput.class.getDeclaredField("moveVector");
                field.setAccessible(true);
                moveVectorField = field;
            }
            catch (Exception exception) {
                return null;
            }
        }
        return moveVectorField;
    }

    private void hMovementInput(ClientInput input) {
        boolean freezeMovement;
        if (!this.restockActive()) {
            SPRINT_LOCK = false;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        SPRINT_LOCK = freezeMovement = (Boolean)this.restockMove.get() == false;
        if (freezeMovement) {
            mc.options.keySprint.setDown(false);
            if (player != null) {
                player.setSprinting(false);
            }
        }
        input.keyPresses = AutosoupModule.withJump(input.keyPresses, false);
        if (freezeMovement) {
            input.keyPresses = Input.EMPTY;
            AutosoupModule.stopMoveVector(input);
            return;
        }
        if (this.rotationHeld) {
            this.releaseRotationForMovement();
        }
    }

    private void abortRestock() {
        this.restocking = false;
        this.restockFinishing = false;
        this.restockDelay = 0;
    }

    private void beginRestockFinish() {
        if (this.restockFinishing) {
            return;
        }
        this.restocking = false;
        this.restockDelay = 0;
        int delay = (Integer)this.restockStartDelay.get();
        if (delay <= 0) {
            return;
        }
        this.restockFinishing = true;
        this.restockWait = System.currentTimeMillis() + (long)delay;
    }

    private boolean restockActive() {
        return this.restocking || this.restockFinishing || this.restockDelay > 0;
    }

    private void dropRotationHold() {
        this.rotationHeld = false;
        hasTargetRotation = false;
        RotationManager.clear();
    }

    private static void stopMoveVector(ClientInput input) {
        Field field = AutosoupModule.moveVectorField();
        if (field == null) {
            return;
        }
        try {
            field.set(input, Vec2.ZERO);
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    private int findHotbarMushroomStew(LocalPlayer player) {
        for (int i = 0; i < 9; ++i) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() != Items.MUSHROOM_STEW) continue;
            return i;
        }
        return -1;
    }

    private List<Integer> collectSoupSlots(LocalPlayer player) {
        ArrayList<Integer> slots = new ArrayList<Integer>();
        for (int slot = 9; slot <= 35; ++slot) {
            ItemStack stack = player.containerMenu.getSlot(slot).getItem();
            if (stack.getItem() != Items.MUSHROOM_STEW) continue;
            slots.add(slot);
        }
        return slots;
    }

    private void beginRotationHold(LocalPlayer player) {
        if (this.rotationHeld) {
            return;
        }
        Rotation last = RotationManager.getLastRotation();
        targetYaw = last.getYaw();
        targetPitch = last.getPitch();
        hasTargetRotation = true;
        this.rotationHeld = true;
    }

    private int findEmptyHotbarSlot(LocalPlayer player) {
        for (int i = 0; i < 9; ++i) {
            if (!player.getInventory().getItem(i).isEmpty()) continue;
            return i;
        }
        return -1;
    }

    private void releaseRotationForMovement() {
        this.rotationHeld = false;
        hasTargetRotation = false;
        RotationManager.clear();
    }

    private boolean playerMoving(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return false;
        }
        ClientInput input = player.input;
        if (input != null) {
            Vec2 move = input.getMoveVector();
            if (move.x != 0.0f || move.y != 0.0f) {
                return true;
            }
            if (input.keyPresses.jump() || input.keyPresses.shift()) {
                return true;
            }
        }
        return player.getDeltaMovement().horizontalDistanceSqr() > 1.0E-6;
    }

    private void tickRestock(Minecraft mc, LocalPlayer player) {
        if (mc.gameMode == null || !player.isAlive()) {
            this.abortRestock();
            return;
        }
        if (this.restockFinishing) {
            if (System.currentTimeMillis() >= this.restockWait) {
                this.restockFinishing = false;
            }
            return;
        }
        if (mc.screen != null) {
            return;
        }
        if (player.containerMenu == null || player.containerMenu.containerId != 0) {
            if (this.restocking || this.restockDelay > 0) {
                this.beginRestockFinish();
            }
            return;
        }
        if (this.restockDelay > 0) {
            --this.restockDelay;
            return;
        }
        if (!this.restocking) {
            if (this.findHotbarMushroomStew(player) != -1) {
                return;
            }
            if (this.findEmptyHotbarSlot(player) == -1) {
                return;
            }
            if (this.collectSoupSlots(player).isEmpty()) {
                return;
            }
            this.restocking = true;
            this.restockWait = System.currentTimeMillis() + (long)((Integer)this.restockStartDelay.get()).intValue();
            this.restockDelay = 0;
            return;
        }
        if (System.currentTimeMillis() < this.restockWait) {
            return;
        }
        List<Integer> candidates = this.collectSoupSlots(player);
        if (this.findEmptyHotbarSlot(player) == -1 || candidates.isEmpty()) {
            this.beginRestockFinish();
            return;
        }
        int slot = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        mc.gameMode.handleInventoryMouseClick(0, slot, 0, ClickType.QUICK_MOVE, (Player)player);
        this.restockDelay = 1;
    }
}

