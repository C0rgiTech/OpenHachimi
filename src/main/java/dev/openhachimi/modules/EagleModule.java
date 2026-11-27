/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.modules.ScaffoldModule;
import dev.openhachimi.render.BlockCounterDisplay;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ListSetting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.ClientInput;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

public class EagleModule
extends Module {
    private final ListSetting minTicks = new ListSetting("Min sneak ticks", 1, 0, 10);
    private final ListSetting maxTicks = new ListSetting("Max sneak ticks", 3, 0, 10);
    private final BooleanSetting onlyBack = new BooleanSetting("Only backward", true);
    private final BooleanSetting ignoreHalfBlocks = new BooleanSetting("Ignore half blocks", true);
    private final BooleanSetting sneakInAir = new BooleanSetting("Sneak in air", true);
    public final BooleanSetting block = new BooleanSetting("Block", false);
    private final BlockCounterDisplay blockCounterDisplay = new BlockCounterDisplay();
    private int ticks;

    public EagleModule() {
        super("Eagle", Category.MOVEMENT);
        this.subscribeMovementInput(this::hMovementInput);
        this.subscribeRender2D(this::hRender2D);
        this.values.add(this.minTicks);
        this.values.add(this.maxTicks);
        this.values.add(this.onlyBack);
        this.values.add(this.ignoreHalfBlocks);
        this.values.add(this.sneakInAir);
        this.values.add(this.block);
    }

    @Override
    public void onEnable() {
        if (!this.blockCounterDisplay.isAnimating()) {
            this.blockCounterDisplay.reset();
        }
    }

    private void hRender2D(GuiGraphics graphics, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            this.blockCounterDisplay.reset();
            return;
        }
        ItemStack held = mc.player.getMainHandItem();
        int count = held.getItem() instanceof BlockItem ? held.getCount() : 0;
        ItemStack displayStack = count > 0 ? held : ItemStack.EMPTY;
        ScaffoldModule scaffold = ModuleManager.getModule(ScaffoldModule.class);
        boolean paired = scaffold != null && scaffold.enabled;
        int reference = held.getItem() instanceof BlockItem ? Math.max(1, held.getMaxStackSize()) : 64;
        this.blockCounterDisplay.render(graphics, displayStack, count, reference, paired ? 19.0f : 30.0f, this.enabled && (Boolean)this.block.get() != false);
    }

    private static Input withShift(Input keys, boolean shift) {
        return new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), shift, keys.sprint());
    }

    @Override
    public boolean shouldRender2DWhenDisabled() {
        return this.blockCounterDisplay.isAnimating();
    }

    private void hMovementInput(ClientInput input) {
        float forward;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (this.ticks > 0) {
            --this.ticks;
        }
        if (((forward = input.getMoveVector().y) <= 0.0f || !((Boolean)this.onlyBack.get()).booleanValue()) && EagleModule.isOnBlockEdge(0.3f, (Boolean)this.ignoreHalfBlocks.get()) && mc.player.onGround()) {
            this.ticks = this.getRandomInRange((Integer)this.minTicks.get(), (Integer)this.maxTicks.get());
        }
        if (this.ticks > 0) {
            input.keyPresses = EagleModule.withShift(input.keyPresses, true);
        }
        if (!(!((Boolean)this.sneakInAir.get()).booleanValue() || mc.player.onGround() || mc.player.isInWater() || mc.player.isInLava() || mc.player.onClimbable() || mc.player.isPassenger() || mc.player.isFallFlying())) {
            input.keyPresses = EagleModule.withShift(input.keyPresses, true);
        }
    }

    private static boolean hasHalfBlockSupport(Minecraft mc, AABB box) {
        int minX = Mth.floor((double)box.minX);
        int maxX = Mth.floor((double)box.maxX);
        int minY = Mth.floor((double)box.minY);
        int maxY = Mth.floor((double)box.maxY) + 1;
        int minZ = Mth.floor((double)box.minZ);
        int maxZ = Mth.floor((double)box.maxZ);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; ++x) {
            for (int y = minY; y <= maxY; ++y) {
                for (int z = minZ; z <= maxZ; ++z) {
                    VoxelShape shape;
                    Block block;
                    pos.set(x, y, z);
                    BlockState state = mc.level.getBlockState((BlockPos)pos);
                    if (state.isAir() || !((block = state.getBlock()) instanceof SlabBlock) && !(block instanceof StairBlock) && !(block instanceof SnowLayerBlock) && !(block instanceof CarpetBlock) && !(block instanceof TrapDoorBlock) || (shape = state.getCollisionShape((BlockGetter)mc.level, (BlockPos)pos)).isEmpty()) continue;
                    return true;
                }
            }
        }
        return false;
    }

    private int getRandomInRange(int min, int max) {
        if (min >= max) {
            return min;
        }
        return ThreadLocalRandom.current().nextInt(min, max + 1);
    }

    boolean isBlockDisplayAnimating() {
        return this.blockCounterDisplay.isAnimating();
    }

    public static boolean isOnBlockEdge(float sensitivity, boolean ignoreHalfBlocks) {
        double lookZ;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return false;
        }
        AABB checkBox = mc.player.getBoundingBox().move(0.0, -0.5, 0.0).inflate((double)(-sensitivity), 0.0, (double)(-sensitivity));
        boolean noCollision = !mc.level.getCollisions((Entity)mc.player, checkBox).iterator().hasNext();
        boolean bl = noCollision;
        if (!noCollision) {
            return false;
        }
        if (!ignoreHalfBlocks) {
            return true;
        }
        AABB looseBox = mc.player.getBoundingBox().move(0.0, -0.5, 0.0).inflate(-0.05, 0.0, -0.05);
        if (EagleModule.hasHalfBlockSupport(mc, looseBox)) {
            return false;
        }
        float yaw = mc.player.getYRot() * ((float)Math.PI / 180);
        double lookX = (double)(-Mth.sin((double)yaw)) * 0.35;
        AABB frontBox = looseBox.move(lookX, 0.0, lookZ = (double)Mth.cos((double)yaw) * 0.35);
        return !EagleModule.hasHalfBlockSupport(mc, frontBox);
    }
}

