/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import com.mojang.blaze3d.platform.InputConstants;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ListSetting;
import java.lang.reflect.Field;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;

public class FastplaceModule
extends Module {
    public ListSetting cps = new ListSetting("CPS", 20, 1, 40);
    private final BooleanSetting offhand = new BooleanSetting("Offhand", false);
    private final BooleanSetting onlyBlock = new BooleanSetting("OnlyBlock", true);
    private float rightCounter = 0.0f;
    private static Field rightClickDelayField = null;
    private static Field clickCountField = null;

    public FastplaceModule() {
        super("FastPlace", Category.PLAYER);
        this.subscribeTick(this::hTick);
        this.onlyBlock.setVisible(new Supplier<Boolean>(){

            @Override
            public Boolean get() {
                return (Boolean)FastplaceModule.this.offhand.get();
            }
        });
        this.values.add(this.cps);
        this.values.add(this.offhand);
        this.values.add(this.onlyBlock);
    }

    static {
        try {
            rightClickDelayField = Minecraft.class.getDeclaredField("f_91068_");
            rightClickDelayField.setAccessible(true);
        }
        catch (NoSuchFieldException e) {
            try {
                rightClickDelayField = Minecraft.class.getDeclaredField("rightClickDelay");
                rightClickDelayField.setAccessible(true);
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
        try {
            clickCountField = KeyMapping.class.getDeclaredField("f_90818_");
            clickCountField.setAccessible(true);
        }
        catch (NoSuchFieldException e) {
            try {
                clickCountField = KeyMapping.class.getDeclaredField("clickCount");
                clickCountField.setAccessible(true);
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
    }

    private void hTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (mc.screen != null) {
            return;
        }
        if (mc.options.keyUse.isDown()) {
            if (!this.shouldFastPlace(mc)) {
                this.rightCounter = 0.0f;
                return;
            }
            if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK) {
                if (rightClickDelayField != null) {
                    try {
                        rightClickDelayField.setInt(mc, 0);
                    }
                    catch (Exception exception) {
                        // empty catch block
                    }
                }
                this.rightCounter += (float)((Integer)this.cps.get()).intValue() / 20.0f;
                if (this.rightCounter >= 1.0f) {
                    KeyMapping.click((InputConstants.Key)mc.options.keyUse.getKey());
                    this.rightCounter -= 1.0f;
                } else if (clickCountField != null) {
                    try {
                        clickCountField.setInt(mc.options.keyUse, 0);
                    }
                    catch (Exception exception) {}
                }
            } else {
                this.rightCounter = 0.0f;
            }
        } else {
            this.rightCounter = 0.0f;
        }
    }

    private boolean isBlockStack(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof BlockItem;
    }

    private boolean shouldFastPlace(Minecraft mc) {
        ItemStack main = mc.player.getMainHandItem();
        ItemStack off = mc.player.getOffhandItem();
        if (((Boolean)this.offhand.get()).booleanValue()) {
            if (((Boolean)this.onlyBlock.get()).booleanValue()) {
                return this.isBlockStack(main) || this.isBlockStack(off);
            }
            return !main.isEmpty() || !off.isEmpty();
        }
        return this.isBlockStack(main);
    }
}

