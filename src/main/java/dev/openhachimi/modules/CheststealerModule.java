/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.InvmanagerModule;
import dev.openhachimi.modules.Module;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ListSetting;
import dev.openhachimi.utils.MSTimer;
import dev.openhachimi.utils.item.ItemUtil;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;

public class CheststealerModule
extends Module {
    private static final MSTimer timer = new MSTimer();
    private static final Random random = new Random();
    private final ListSetting minDelay = new ListSetting("Min Delay", 125, 0, 1000);
    private final ListSetting delay = new ListSetting("Delay", 150, 0, 1000);
    private final BooleanSetting closeDelay = new BooleanSetting("Close Delay", true);
    private final ListSetting cDelay = new ListSetting("Close Delay Number", 150, 0, 1000);
    private final BooleanSetting pickEnderChest = new BooleanSetting("Ender Chest", false);
    private final ListSetting openDelay = new ListSetting("Open Delay", 200, 0, 2000);
    private long chestOpenedAt = 0L;
    private Screen lastTickScreen;

    public CheststealerModule() {
        super("ChestStealer", Category.PLAYER);
        this.subscribeTick(this::hTick);
        this.values.add(this.minDelay);
        this.values.add(this.delay);
        this.values.add(this.closeDelay);
        this.values.add(this.cDelay);
        this.values.add(this.pickEnderChest);
    }

    private void hTick() {
        Screen currentScreen;
        block3: {
            int nextDelay;
            ChestMenu menu;
            Minecraft mc;
            block5: {
                ContainerScreen container;
                block4: {
                    mc = Minecraft.getInstance();
                    currentScreen = mc.screen;
                    if (!(currentScreen instanceof ContainerScreen)) break block3;
                    container = (ContainerScreen)currentScreen;
                    if (!(container.getMenu() instanceof ChestMenu)) {
                        return;
                    }
                    menu = (ChestMenu)container.getMenu();
                    if (currentScreen == this.lastTickScreen) break block4;
                    timer.reset();
                    this.chestOpenedAt = System.currentTimeMillis();
                    break block3;
                }
                String chestTitle = container.getTitle().getString();
                String chest = Component.translatable((String)"container.chest").getString();
                String largeChest = Component.translatable((String)"container.chestDouble").getString();
                String enderChest = Component.translatable((String)"container.enderchest").getString();
                if (!chestTitle.equals(chest) && !chestTitle.equals(largeChest) && !chestTitle.equals("Chest") && (!((Boolean)this.pickEnderChest.get()).booleanValue() || !chestTitle.equals(enderChest))) break block3;
                nextDelay = Math.max((Integer)this.minDelay.get(), (int)((double)((Integer)this.delay.get()).intValue() + random.nextGaussian() * 50.0));
                if (!this.isChestEmpty(menu) || !timer.delay(nextDelay)) break block5;
                if (mc.player == null || !((Boolean)this.closeDelay.get()).booleanValue() || !timer.delay(((Integer)this.cDelay.get()).intValue())) break block3;
                mc.player.closeContainer();
                timer.reset();
                break block3;
            }
            if (System.currentTimeMillis() - this.chestOpenedAt >= (long)((Integer)this.openDelay.get()).intValue()) {
                List<Integer> slots = IntStream.range(0, menu.getRowCount() * 9).boxed().collect(Collectors.toList());
                Collections.shuffle(slots);
                for (Integer pSlotId : slots) {
                    ItemStack stack = menu.getSlot(pSlotId.intValue()).getItem();
                    if (!CheststealerModule.isItemUseful(stack) || !CheststealerModule.isBestItemInChest(menu, stack) || !timer.delay(nextDelay)) continue;
                    mc.gameMode.handleInventoryMouseClick(menu.containerId, pSlotId.intValue(), 0, ClickType.QUICK_MOVE, (Player)mc.player);
                    timer.reset();
                    break;
                }
            }
        }
        this.lastTickScreen = currentScreen;
    }

    private static boolean isSeedItem(ItemStack stack) {
        Item item = stack.getItem();
        if (!(item instanceof BlockItem)) {
            return false;
        }
        Block block = ((BlockItem)item).getBlock();
        return block instanceof CropBlock || block instanceof StemBlock || block instanceof NetherWartBlock;
    }

    private static boolean isSword(ItemStack stack) {
        return stack.is(ItemTags.SWORDS);
    }

    private static EquipmentSlot armorSlot(ItemStack stack) {
        Equippable equippable = (Equippable)stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null) {
            return null;
        }
        EquipmentSlot slot = equippable.slot();
        if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) {
            return null;
        }
        return ItemUtil.isArmorPiece(stack, slot) ? slot : null;
    }

    private static boolean isPickaxe(ItemStack stack) {
        return stack.is(ItemTags.PICKAXES);
    }

    public static boolean isWorking() {
        return !timer.delay(3L);
    }

    private static boolean isShovel(ItemStack stack) {
        return stack.is(ItemTags.SHOVELS);
    }

    public static boolean isItemUseful(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (ItemUtil.isGodItem(stack) || ItemUtil.isSharpnessAxe(stack)) {
            return true;
        }
        EquipmentSlot armorSlot = CheststealerModule.armorSlot(stack);
        if (armorSlot != null) {
            float bestArmor;
            float protection = ItemUtil.getProtection(stack);
            return !(protection <= (bestArmor = ItemUtil.getBestArmorScore(armorSlot)));
        }
        if (CheststealerModule.isSword(stack)) {
            float bestDamage;
            float damage = ItemUtil.getSwordDamage(stack);
            return !(damage <= (bestDamage = ItemUtil.getBestSwordDamage()));
        }
        if (CheststealerModule.isPickaxe(stack)) {
            float bestScore;
            float score = ItemUtil.getToolScore(stack);
            return !(score <= (bestScore = ItemUtil.getBestPickaxeScore()));
        }
        if (stack.getItem() instanceof AxeItem) {
            float bestScore;
            float score = ItemUtil.getToolScore(stack);
            return !(score <= (bestScore = ItemUtil.getBestAxeScore()));
        }
        if (CheststealerModule.isShovel(stack)) {
            float bestScore;
            float score = ItemUtil.getToolScore(stack);
            return !(score <= (bestScore = ItemUtil.getBestShovelScore()));
        }
        if (stack.getItem() instanceof CrossbowItem) {
            float bestScore;
            float score = ItemUtil.getCrossbowScore(stack);
            return !(score <= (bestScore = ItemUtil.getBestCrossbowScore()));
        }
        if (stack.getItem() instanceof BowItem && ItemUtil.isPunchBow(stack)) {
            float bestScore;
            float score = ItemUtil.getPunchBowScore(stack);
            return !(score <= (bestScore = ItemUtil.getBestPunchBowScore()));
        }
        if (stack.getItem() instanceof BowItem && ItemUtil.isPowerBow(stack)) {
            float bestScore;
            float score = ItemUtil.getPowerBowScore(stack);
            return !(score <= (bestScore = ItemUtil.getBestPowerBowScore()));
        }
        if (stack.getItem() == Items.COMPASS) {
            return !ItemUtil.hasItem(stack.getItem());
        }
        if (stack.getItem() == Items.WATER_BUCKET && ItemUtil.getItemCount(Items.WATER_BUCKET) >= InvmanagerModule.getWaterBucketCount()) {
            return false;
        }
        if (stack.getItem() == Items.LAVA_BUCKET && ItemUtil.getItemCount(Items.LAVA_BUCKET) >= InvmanagerModule.getLavaBucketCount()) {
            return false;
        }
        if (stack.getItem() instanceof BlockItem && ItemUtil.isValidStack(stack) && ItemUtil.getBlockCountInInventory() + stack.getCount() >= InvmanagerModule.getMaxBlockSize()) {
            return false;
        }
        if (stack.getItem() == Items.ARROW && ItemUtil.getItemCount(Items.ARROW) + stack.getCount() >= InvmanagerModule.getMaxArrowSize()) {
            return false;
        }
        if (stack.getItem() instanceof FishingRodItem && ItemUtil.getItemCount(Items.FISHING_ROD) >= 1) {
            return false;
        }
        if (stack.getItem() != Items.SNOWBALL && stack.getItem() != Items.EGG || ItemUtil.getItemCount(Items.SNOWBALL) + ItemUtil.getItemCount(Items.EGG) + stack.getCount() < InvmanagerModule.getMaxProjectileSize() && InvmanagerModule.shouldKeepProjectile()) {
            return !CheststealerModule.isSeedItem(stack) && ItemUtil.isCommonItemUseful(stack);
        }
        return false;
    }

    private static boolean isBestItemInChest(ChestMenu menu, ItemStack stack) {
        if (!ItemUtil.isGodItem(stack) && !ItemUtil.isSharpnessAxe(stack)) {
            for (int i = 0; i < menu.getRowCount() * 9; ++i) {
                boolean better;
                EquipmentSlot checkSlot;
                ItemStack checkStack = menu.getSlot(i).getItem();
                EquipmentSlot stackSlot = CheststealerModule.armorSlot(stack);
                if (stackSlot != null && (checkSlot = CheststealerModule.armorSlot(checkStack)) != null && stackSlot == checkSlot && ItemUtil.getProtection(checkStack) > ItemUtil.getProtection(stack)) {
                    return false;
                }
                if (CheststealerModule.isSword(stack) && CheststealerModule.isSword(checkStack)) {
                    better = ItemUtil.getSwordDamage(checkStack) > ItemUtil.getSwordDamage(stack);
                } else if (CheststealerModule.isPickaxe(stack) && CheststealerModule.isPickaxe(checkStack)) {
                    better = ItemUtil.getToolScore(checkStack) > ItemUtil.getToolScore(stack);
                } else if (stack.getItem() instanceof AxeItem && checkStack.getItem() instanceof AxeItem) {
                    better = ItemUtil.getToolScore(checkStack) > ItemUtil.getToolScore(stack);
                } else {
                    boolean bl = better = CheststealerModule.isShovel(stack) && CheststealerModule.isShovel(checkStack) && ItemUtil.getToolScore(checkStack) > ItemUtil.getToolScore(stack);
                }
                if (!better) continue;
                return false;
            }
            return true;
        }
        return true;
    }

    private boolean isChestEmpty(ChestMenu menu) {
        for (int i = 0; i < menu.getRowCount() * 9; ++i) {
            ItemStack item = menu.getSlot(i).getItem();
            if (item.isEmpty() || !CheststealerModule.isItemUseful(item) || !CheststealerModule.isBestItemInChest(menu, item)) continue;
            return false;
        }
        return true;
    }
}

