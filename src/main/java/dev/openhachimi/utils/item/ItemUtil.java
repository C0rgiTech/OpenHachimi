/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.item;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PlayerHeadItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FungusBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.SlabBlock;

public class ItemUtil {
    public static final List<Block> blacklistedBlocks = Arrays.asList(Blocks.AIR, Blocks.WATER, Blocks.LAVA, Blocks.ENCHANTING_TABLE, Blocks.GLASS_PANE, Blocks.IRON_BARS, Blocks.SNOW, Blocks.COAL_ORE, Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE, Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.TORCH, Blocks.ANVIL, Blocks.NOTE_BLOCK, Blocks.JUKEBOX, Blocks.TNT, Blocks.GOLD_ORE, Blocks.IRON_ORE, Blocks.LAPIS_ORE, Blocks.STONE_PRESSURE_PLATE, Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE, Blocks.STONE_BUTTON, Blocks.LEVER, Blocks.TALL_GRASS, Blocks.TRIPWIRE, Blocks.TRIPWIRE_HOOK, Blocks.RAIL, Blocks.CORNFLOWER, Blocks.RED_MUSHROOM, Blocks.BROWN_MUSHROOM, Blocks.VINE, Blocks.SUNFLOWER, Blocks.LADDER, Blocks.FURNACE, Blocks.SAND, Blocks.CACTUS, Blocks.DISPENSER, Blocks.DROPPER, Blocks.CRAFTING_TABLE, Blocks.COBWEB, Blocks.PUMPKIN, Blocks.COBBLESTONE_WALL, Blocks.OAK_FENCE, Blocks.REDSTONE_TORCH, Blocks.FLOWER_POT);
    private static final Minecraft mc = Minecraft.getInstance();

    public static boolean isGodItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() == Items.GOLDEN_AXE && ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.SHARPNESS) > 100) {
            return true;
        }
        if (stack.getItem() == Items.SLIME_BALL && ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.KNOCKBACK) > 1) {
            return true;
        }
        return stack.getItem() == Items.TOTEM_OF_UNDYING || stack.getItem() == Items.END_CRYSTAL;
    }

    public static boolean isPunchBow(ItemStack stack) {
        return ItemUtil.getPunchBowScore(stack) > 10.0f && ItemUtil.isItemValid(stack);
    }

    public static boolean isPowerBow(ItemStack stack) {
        return ItemUtil.getPowerBowScore(stack) > 10.0f && ItemUtil.isItemValid(stack);
    }

    public static ItemStack getBestAxe() {
        ItemStack best = null;
        float maxScore = -1.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !(item.getItem() instanceof AxeItem) || ItemUtil.isSharpnessAxe(item) || !ItemUtil.isItemValid(item) || !((score = ItemUtil.getToolScore(item)) > maxScore)) continue;
            maxScore = score;
            best = item;
        }
        return best;
    }

    public static boolean isKBBall(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.getItem() == Items.SLIME_BALL && ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.KNOCKBACK) > 1;
    }

    public static boolean isKBStick(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.getItem() == Items.STICK && ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.KNOCKBACK) > 1;
    }

    public static boolean isGodAxe(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.getItem() == Items.GOLDEN_AXE && ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.SHARPNESS) > 100;
    }

    public static boolean hasItem(Item checkItem) {
        for (ItemStack item : ItemUtil.getAllItems()) {
            if (item.isEmpty() || item.getItem() != checkItem) continue;
            return true;
        }
        return false;
    }

    public static int getItemCount(Item checkItem) {
        int count = 0;
        for (ItemStack item : ItemUtil.getAllItems()) {
            if (item.isEmpty() || item.getItem() != checkItem) continue;
            count += item.getCount();
        }
        return count;
    }

    public static float getAttackDamage(ItemStack stack) {
        ItemAttributeModifiers modifiers = (ItemAttributeModifiers)stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers == null) {
            return 0.0f;
        }
        float total = 0.0f;
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (!entry.attribute().is(Attributes.ATTACK_DAMAGE) || entry.modifier().operation() != AttributeModifier.Operation.ADD_VALUE) continue;
            total += (float)entry.modifier().amount();
        }
        return total;
    }

    public static int getPunchLevel(ItemStack stack) {
        return ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.PUNCH);
    }

    public static boolean isArmorPiece(ItemStack stack, EquipmentSlot slot) {
        Equippable equippable = ItemUtil.getEquippable(stack);
        return equippable != null && equippable.slot() == slot && ItemUtil.getArmorMaterialScore(equippable) >= 0;
    }

    public static float getProtection(ItemStack itemStack) {
        int material;
        if (itemStack == null || itemStack.isEmpty()) {
            return 0.0f;
        }
        int valence = 0;
        Equippable equippable = ItemUtil.getEquippable(itemStack);
        if (equippable != null && (material = ItemUtil.getArmorMaterialScore(equippable)) > 0) {
            valence += material;
        }
        return valence += ItemUtil.getEnchantLevel(itemStack, (ResourceKey<Enchantment>)Enchantments.PROTECTION);
    }

    public static float getSwordDamage(ItemStack stack) {
        int sharpness;
        if (stack == null || stack.isEmpty()) {
            return 0.0f;
        }
        float valence = 0.0f;
        if (stack.is(ItemTags.SWORDS)) {
            valence += ItemUtil.getAttackDamage(stack) + 1.0f;
        }
        if ((sharpness = ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.SHARPNESS)) > 0) {
            valence += ItemUtil.getSharpnessBonus(sharpness);
        }
        return valence;
    }

    public static float getBestArmorScore(EquipmentSlot slot) {
        float maxScore = 0.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !ItemUtil.isArmorPiece(item, slot) || !((score = ItemUtil.getProtection(item)) > maxScore)) continue;
            maxScore = score;
        }
        return maxScore;
    }

    public static boolean isSharpnessAxe(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof AxeItem)) {
            return false;
        }
        int itemEnchantmentLevel = ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.SHARPNESS);
        return itemEnchantmentLevel >= 8 && itemEnchantmentLevel < 50;
    }

    public static float getBestShovelScore() {
        float maxScore = 0.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !(item.getItem() instanceof ShovelItem) || !ItemUtil.isItemValid(item) || !((score = ItemUtil.getToolScore(item)) > maxScore)) continue;
            maxScore = score;
        }
        return maxScore;
    }

    public static float getBestCrossbowScore() {
        float maxScore = 0.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !(item.getItem() instanceof CrossbowItem) || !ItemUtil.isItemValid(item) || !((score = ItemUtil.getCrossbowScore(item)) > maxScore)) continue;
            maxScore = score;
        }
        return maxScore;
    }

    public static float getPunchBowScore(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BowItem)) {
            return 0.0f;
        }
        float valence = 10.0f;
        valence += (float)ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.PUNCH);
        valence += (float)ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.INFINITY);
        valence += (float)ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.FLAME);
        return (valence += (float)ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.POWER) / 10.0f) + (float)stack.getDamageValue() / (float)stack.getMaxDamage();
    }

    public static float getBestPowerBowScore() {
        float maxScore = 0.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !(item.getItem() instanceof BowItem) || !ItemUtil.isItemValid(item) || !((score = ItemUtil.getPowerBowScore(item)) > maxScore)) continue;
            maxScore = score;
        }
        return maxScore;
    }

    public static boolean isValidStack(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof BlockItem) || stack.getCount() <= 1 || !ItemUtil.isItemValid(stack)) {
            return false;
        }
        String string = stack.getDisplayName().getString();
        if (string.contains("Click") || string.contains("\u70b9\u51fb") || stack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS)) {
            return false;
        }
        Block block = ((BlockItem)stack.getItem()).getBlock();
        if (block instanceof FlowerBlock || block instanceof BushBlock || block instanceof FungusBlock || block instanceof CropBlock) {
            return false;
        }
        return !(block instanceof SlabBlock) && !blacklistedBlocks.contains(block);
    }

    public static int getBlockCountInInventory() {
        int sum = 0;
        for (ItemStack item : ItemUtil.getAllItems()) {
            if (item.isEmpty() || !(item.getItem() instanceof BlockItem) || !ItemUtil.isValidStack(item) || !ItemUtil.isItemValid(item)) continue;
            sum += item.getCount();
        }
        return sum;
    }

    public static float getPowerBowScore(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BowItem)) {
            return 0.0f;
        }
        float valence = 10.0f;
        valence += (float)ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.PUNCH) / 10.0f;
        valence += (float)ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.INFINITY);
        valence += (float)ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.FLAME);
        return (valence += (float)ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.POWER)) + (float)stack.getDamageValue() / (float)stack.getMaxDamage();
    }

    public static float getBestPickaxeScore() {
        float maxScore = 0.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !item.is(ItemTags.PICKAXES) || !ItemUtil.isItemValid(item) || !((score = ItemUtil.getToolScore(item)) > maxScore)) continue;
            maxScore = score;
        }
        return maxScore;
    }

    public static float getCrossbowScore(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof CrossbowItem)) {
            return 0.0f;
        }
        int valence = 0;
        valence += ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.QUICK_CHARGE);
        valence += ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.MULTISHOT);
        return valence += ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.PIERCING);
    }

    public static boolean isCommonItemUseful(ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        Item item = stack.getItem();
        if (item instanceof BlockItem) {
            BlockItem block = (BlockItem)item;
            if (block.getBlock() == Blocks.ENCHANTING_TABLE) {
                return false;
            }
            return block.getBlock() != Blocks.COBWEB;
        }
        if (item == Items.BOOK || item instanceof ExperienceBottleItem || item instanceof FireworkRocketItem) {
            return false;
        }
        if (item == Items.WHEAT_SEEDS || item == Items.BEETROOT_SEEDS || item == Items.MELON_SEEDS || item == Items.PUMPKIN_SEEDS) {
            return false;
        }
        return item != Items.FLINT_AND_STEEL;
    }

    public static float getCurrentArmorScore(EquipmentSlot slot) {
        if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
            return ItemUtil.getProtection(ItemUtil.mc.player.getItemBySlot(slot));
        }
        return 0.0f;
    }

    public static ItemStack getBestSword() {
        ItemStack best = null;
        float maxScore = -1.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !item.is(ItemTags.SWORDS) || !((score = ItemUtil.getSwordDamage(item)) > maxScore)) continue;
            maxScore = score;
            best = item;
        }
        return best;
    }

    public static float getBestPunchBowScore() {
        float maxScore = 0.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !(item.getItem() instanceof BowItem) || !ItemUtil.isItemValid(item) || !((score = ItemUtil.getPunchBowScore(item)) > maxScore)) continue;
            maxScore = score;
        }
        return maxScore;
    }

    public static float getBestSwordDamage() {
        float maxScore = 0.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !item.is(ItemTags.SWORDS) || !((score = ItemUtil.getSwordDamage(item)) > maxScore)) continue;
            maxScore = score;
        }
        return maxScore;
    }

    public static float getToolScore(ItemStack stack) {
        if (stack == null || stack.isEmpty() || ItemUtil.isGodItem(stack) || ItemUtil.isSharpnessAxe(stack)) {
            return 0.0f;
        }
        float valence = 0.0f;
        if (stack.is(ItemTags.PICKAXES)) {
            valence += stack.getDestroySpeed(Blocks.STONE.defaultBlockState());
        } else if (stack.is(ItemTags.AXES)) {
            valence += stack.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState());
        } else if (stack.is(ItemTags.SHOVELS)) {
            valence += stack.getDestroySpeed(Blocks.DIRT.defaultBlockState());
        } else {
            return 0.0f;
        }
        int efficiency = ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.EFFICIENCY);
        if (efficiency > 0) {
            valence += (float)efficiency * 0.0075f;
        }
        return valence;
    }

    public static float getBestAxeScore() {
        float maxScore = 0.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !(item.getItem() instanceof AxeItem) || ItemUtil.isSharpnessAxe(item) || !ItemUtil.isItemValid(item) || !((score = ItemUtil.getToolScore(item)) > maxScore)) continue;
            maxScore = score;
        }
        return maxScore;
    }

    public static ItemStack getWorstBlock() {
        ItemStack worst = null;
        int minCount = Integer.MAX_VALUE;
        for (ItemStack item : ItemUtil.getAllItems()) {
            if (item.isEmpty() || !(item.getItem() instanceof BlockItem) || !ItemUtil.isValidStack(item) || !ItemUtil.isItemValid(item) || item.getCount() >= minCount) continue;
            minCount = item.getCount();
            worst = item;
        }
        return worst;
    }

    public static ItemStack getBestShovel() {
        ItemStack best = null;
        float maxScore = -1.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !(item.getItem() instanceof ShovelItem) || !ItemUtil.isItemValid(item) || !((score = ItemUtil.getToolScore(item)) > maxScore)) continue;
            maxScore = score;
            best = item;
        }
        return best;
    }

    public static ItemStack getBestPunchBow() {
        ItemStack best = null;
        float maxScore = -1.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !(item.getItem() instanceof BowItem) || !ItemUtil.isItemValid(item) || !((score = ItemUtil.getPunchBowScore(item)) > maxScore)) continue;
            maxScore = score;
            best = item;
        }
        return best;
    }

    public static ItemStack getBestPowerBow() {
        ItemStack best = null;
        float maxScore = -1.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !(item.getItem() instanceof BowItem) || !ItemUtil.isItemValid(item) || !((score = ItemUtil.getPowerBowScore(item)) > maxScore)) continue;
            maxScore = score;
            best = item;
        }
        return best;
    }

    public static boolean shouldDisableFeatures() {
        for (ItemStack item : ItemUtil.getAllItems()) {
            String string;
            if (item.isEmpty() || !(string = item.getDisplayName().getString()).contains("\u957f\u6309\u70b9\u51fb") && !string.contains("\u70b9\u51fb\u4f7f\u7528") && !string.contains("\u79bb\u5f00\u6e38\u620f") && !string.contains("\u9009\u62e9\u4e00\u4e2a\u961f\u4f0d") && !string.contains("\u518d\u6765\u4e00\u5c40")) continue;
            return true;
        }
        return false;
    }

    public static int getItemSlot(Item item) {
        NonNullList items = ItemUtil.mc.player.getInventory().getNonEquipmentItems();
        for (int i = 0; i < items.size(); ++i) {
            if (((ItemStack)items.get(i)).getItem() != item) continue;
            return i;
        }
        return -1;
    }

    public static boolean isItemValid(ItemStack s) {
        if (!s.isEmpty()) {
            if (s.getItem() instanceof PlayerHeadItem) {
                return false;
            }
            String string = s.getDisplayName().getString();
            if (string.contains("Click") || string.contains("Right") || string.contains("\u70b9\u51fb") || string.contains("Teleport") || string.contains("\u4f7f\u7528") || string.contains("\u4f20\u9001") || string.contains("\u518d\u6765")) {
                return false;
            }
        }
        return true;
    }

    public static ItemStack getWorstProjectile() {
        ItemStack worst = null;
        int minCount = Integer.MAX_VALUE;
        for (ItemStack item : ItemUtil.getAllItems()) {
            if (item.isEmpty() || item.getItem() != Items.EGG && item.getItem() != Items.SNOWBALL || item.getCount() >= minCount) continue;
            minCount = item.getCount();
            worst = item;
        }
        return worst;
    }

    public static float getAxeDamage(ItemStack stack) {
        int sharpness;
        if (stack == null || stack.isEmpty()) {
            return 0.0f;
        }
        float valence = 0.0f;
        Item item = stack.getItem();
        if (item instanceof AxeItem && ItemUtil.isSharpnessAxe(stack)) {
            if (item == Items.WOODEN_AXE || item == Items.GOLDEN_AXE) {
                valence += 4.0f;
            } else if (item == Items.STONE_AXE) {
                valence += 5.0f;
            } else if (item == Items.IRON_AXE) {
                valence += 6.0f;
            } else if (item == Items.DIAMOND_AXE) {
                valence += 7.0f;
            }
        }
        if ((sharpness = ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.SHARPNESS)) > 0) {
            valence += ItemUtil.getSharpnessBonus(sharpness);
        }
        return valence;
    }

    public static int getItemStackSlot(ItemStack stack) {
        if (stack == null) {
            return -1;
        }
        NonNullList items = ItemUtil.mc.player.getInventory().getNonEquipmentItems();
        for (int i = 0; i < items.size(); ++i) {
            if (items.get(i) != stack) continue;
            return i;
        }
        return -1;
    }

    public static ItemStack getFishingRod() {
        for (ItemStack item : ItemUtil.getAllItems()) {
            if (item.isEmpty() || !(item.getItem() instanceof FishingRodItem) || !ItemUtil.isItemValid(item)) continue;
            return item;
        }
        return null;
    }

    public static ItemStack getBestShapeAxe() {
        ItemStack best = null;
        float maxScore = -1.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !(item.getItem() instanceof AxeItem) || !ItemUtil.isSharpnessAxe(item) || !ItemUtil.isItemValid(item) || ItemUtil.isGodAxe(item) || !((score = ItemUtil.getAxeDamage(item)) > maxScore)) continue;
            maxScore = score;
            best = item;
        }
        return best;
    }

    public static ItemStack getBestBlock() {
        ItemStack best = null;
        int maxCount = -1;
        for (ItemStack item : ItemUtil.getAllItems()) {
            if (item.isEmpty() || !(item.getItem() instanceof BlockItem) || !ItemUtil.isValidStack(item) || !ItemUtil.isItemValid(item) || item.getCount() <= maxCount) continue;
            maxCount = item.getCount();
            best = item;
        }
        return best;
    }

    public static ItemStack getBestPickaxe() {
        ItemStack best = null;
        float maxScore = -1.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !item.is(ItemTags.PICKAXES) || !ItemUtil.isItemValid(item) || !((score = ItemUtil.getToolScore(item)) > maxScore)) continue;
            maxScore = score;
            best = item;
        }
        return best;
    }

    public static ItemStack getBestProjectile() {
        ItemStack best = null;
        int maxCount = -1;
        for (ItemStack item : ItemUtil.getAllItems()) {
            if (item.isEmpty() || item.getItem() != Items.EGG && item.getItem() != Items.SNOWBALL || !ItemUtil.isItemValid(item) || item.getCount() <= maxCount) continue;
            maxCount = item.getCount();
            best = item;
        }
        return best;
    }

    public static ItemStack getWorstArrow() {
        ItemStack worst = null;
        int minCount = Integer.MAX_VALUE;
        for (ItemStack item : ItemUtil.getAllItems()) {
            if (item.isEmpty() || !(item.getItem() instanceof ArrowItem) || !ItemUtil.isItemValid(item) || item.getCount() >= minCount) continue;
            minCount = item.getCount();
            worst = item;
        }
        return worst;
    }

    public static ItemStack getBestCrossbow() {
        ItemStack best = null;
        float maxScore = -1.0f;
        for (ItemStack item : ItemUtil.getAllItems()) {
            float score;
            if (item.isEmpty() || !(item.getItem() instanceof CrossbowItem) || !ItemUtil.isItemValid(item) || !((score = ItemUtil.getCrossbowScore(item)) > maxScore)) continue;
            maxScore = score;
            best = item;
        }
        return best;
    }

    public static boolean isEnchantedGApple(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == Items.ENCHANTED_GOLDEN_APPLE;
    }

    public static int getPowerLevel(ItemStack stack) {
        return ItemUtil.getEnchantLevel(stack, (ResourceKey<Enchantment>)Enchantments.POWER);
    }

    public static float getSharpnessBonus(int level) {
        return 1.0f + (float)Math.max(0, level - 1) * 0.5f;
    }

    public static int findEmptyInventory() {
        NonNullList items = ItemUtil.mc.player.getInventory().getNonEquipmentItems();
        for (int i = 9; i < items.size(); ++i) {
            if (!((ItemStack)items.get(i)).isEmpty()) continue;
            return i;
        }
        return -1;
    }

    public static Equippable getEquippable(ItemStack stack) {
        return (Equippable)stack.get(DataComponents.EQUIPPABLE);
    }

    public static int getArmorMaterialScore(Equippable equippable) {
        ResourceKey asset = equippable.assetId().orElse(null);
        if (asset == null) {
            return -1;
        }
        if (asset == EquipmentAssets.LEATHER) {
            return 100;
        }
        if (asset == EquipmentAssets.CHAINMAIL) {
            return 200;
        }
        if (asset == EquipmentAssets.IRON) {
            return 400;
        }
        if (asset == EquipmentAssets.GOLD) {
            return 300;
        }
        if (asset == EquipmentAssets.DIAMOND) {
            return 500;
        }
        if (asset == EquipmentAssets.NETHERITE) {
            return 600;
        }
        if (asset == EquipmentAssets.TURTLE_SCUTE || asset == EquipmentAssets.ARMADILLO_SCUTE || asset == EquipmentAssets.COPPER) {
            return 0;
        }
        return -1;
    }

    public static boolean isEndCrystal(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == Items.END_CRYSTAL;
    }

    public static boolean isGoldenHead(ItemStack e) {
        if (e.isEmpty()) {
            return false;
        }
        Item item = e.getItem();
        if (item instanceof BlockItem) {
            BlockItem item2 = (BlockItem)item;
            return item2.getBlock() instanceof SkullBlock;
        }
        return false;
    }

    public static int getEnchantLevel(ItemStack stack, ResourceKey<Enchantment> enchantment) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        ItemEnchantments enchantments = stack.getEnchantments();
        for (Holder holder : enchantments.keySet()) {
            if (!holder.is(enchantment)) continue;
            return enchantments.getLevel(holder);
        }
        return 0;
    }

    public static int findEmptySlot() {
        NonNullList items = ItemUtil.mc.player.getInventory().getNonEquipmentItems();
        for (int i = 0; i < 9; ++i) {
            if (!((ItemStack)items.get(i)).isEmpty()) continue;
            return i;
        }
        return -1;
    }

    public static Integer findItemHotbar(Item item) {
        NonNullList items = ItemUtil.mc.player.getInventory().getNonEquipmentItems();
        for (int i = 0; i < 9; ++i) {
            if (((ItemStack)items.get(i)).getItem() != item) continue;
            return i;
        }
        return null;
    }

    public static List<ItemStack> getAllItems() {
        ArrayList<ItemStack> list = new ArrayList<ItemStack>(40);
        list.addAll((Collection<ItemStack>)ItemUtil.mc.player.getInventory().getNonEquipmentItems());
        list.add(ItemUtil.mc.player.getItemBySlot(EquipmentSlot.FEET));
        list.add(ItemUtil.mc.player.getItemBySlot(EquipmentSlot.LEGS));
        list.add(ItemUtil.mc.player.getItemBySlot(EquipmentSlot.CHEST));
        list.add(ItemUtil.mc.player.getItemBySlot(EquipmentSlot.HEAD));
        return list;
    }
}

