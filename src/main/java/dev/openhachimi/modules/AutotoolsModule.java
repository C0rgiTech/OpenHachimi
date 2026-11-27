/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.settings.BooleanSetting;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class AutotoolsModule
extends Module {
    public static AutotoolsModule INSTANCE;
    private final BooleanSetting switchBack = new BooleanSetting("Switch Back", true);
    private final BooleanSetting sneakTrigger = new BooleanSetting("Press shift", true);
    private int originSlot = -1;

    public AutotoolsModule() {
        super("AutoTools", Category.PLAYER);
        this.subscribeTick(this::hTick);
        INSTANCE = this;
        this.values.add(this.switchBack);
        this.values.add(this.sneakTrigger);
    }

    @Override
    public void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (((Boolean)this.switchBack.get()).booleanValue()) {
            this.restoreOriginalSlot(mc);
        } else {
            this.originSlot = -1;
        }
    }

    private void hTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gameMode == null) {
            return;
        }
        boolean canTrigger = (Boolean)this.sneakTrigger.get() == false || mc.player.isShiftKeyDown();
        boolean bl = canTrigger;
        if (canTrigger && mc.gameMode.isDestroying()) {
            BlockHitResult hitResult;
            int bestTool;
            if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK && (bestTool = this.getBestTool(mc, (hitResult = (BlockHitResult)mc.hitResult).getBlockPos())) != -1 && bestTool != mc.player.getInventory().getSelectedSlot()) {
                this.originSlot = mc.player.getInventory().getSelectedSlot();
                mc.player.getInventory().setSelectedSlot(bestTool);
            }
            return;
        }
        if (((Boolean)this.switchBack.get()).booleanValue()) {
            this.restoreOriginalSlot(mc);
        }
    }

    private boolean isGodItem(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return false;
        }
        if (itemStack.getItem() instanceof AxeItem && itemStack.getItem() == Items.GOLDEN_AXE && AutotoolsModule.enchantmentLevel(itemStack, (ResourceKey<Enchantment>)Enchantments.SHARPNESS) > 100) {
            return true;
        }
        if (itemStack.getItem() == Items.SLIME_BALL && AutotoolsModule.enchantmentLevel(itemStack, (ResourceKey<Enchantment>)Enchantments.KNOCKBACK) > 1) {
            return true;
        }
        return itemStack.getItem() == Items.TOTEM_OF_UNDYING || itemStack.getItem() == Items.END_CRYSTAL;
    }

    public static boolean shouldBlockAimAssist() {
        AutotoolsModule config = INSTANCE;
        Minecraft mc = Minecraft.getInstance();
        return config != null && config.enabled && (Boolean)config.sneakTrigger.get() != false && mc.player != null && mc.player.isShiftKeyDown();
    }

    private static int enchantmentLevel(ItemStack stack, ResourceKey<Enchantment> key) {
        int level = 0;
        for (Object2IntMap.Entry entry : stack.getEnchantments().entrySet()) {
            Holder holder = (Holder)entry.getKey();
            if (!holder.is(key) || entry.getIntValue() <= level) continue;
            level = entry.getIntValue();
        }
        return level;
    }

    private int getBestTool(Minecraft mc, BlockPos pos) {
        BlockState blockState = mc.level.getBlockState(pos);
        Block block = blockState.getBlock();
        int slot = 0;
        float damage = 1.0f;
        for (int index = 0; index < 9; ++index) {
            int efficiency;
            ItemStack itemStack = mc.player.getInventory().getItem(index);
            if (this.isGodItem(itemStack) || itemStack.isEmpty() || blockState.isAir() || itemStack.is(ItemTags.SWORDS) && !(block instanceof WebBlock)) continue;
            float destroySpeed = itemStack.getDestroySpeed(blockState);
            if (destroySpeed > 1.0f && !(block instanceof DropExperienceBlock) && !(block instanceof RedStoneOreBlock) && (efficiency = AutotoolsModule.enchantmentLevel(itemStack, (ResourceKey<Enchantment>)Enchantments.EFFICIENCY)) > 0) {
                destroySpeed += (float)(efficiency * efficiency + 1);
            }
            if (!(destroySpeed > damage)) continue;
            slot = index;
            damage = destroySpeed;
        }
        return damage > 1.0f ? slot : -1;
    }

    private void restoreOriginalSlot(Minecraft mc) {
        if (this.originSlot == -1) {
            return;
        }
        if (mc.player != null) {
            mc.player.getInventory().setSelectedSlot(this.originSlot);
        }
        this.originSlot = -1;
    }
}

