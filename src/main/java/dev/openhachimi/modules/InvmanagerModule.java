/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.CheststealerModule;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ListSetting;
import dev.openhachimi.settings.ModeSetting;
import dev.openhachimi.utils.MSTimer;
import dev.openhachimi.utils.item.ItemUtil;
import dev.openhachimi.utils.player.MoveUtil;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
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

public class InvmanagerModule
extends Module {
    private static final MSTimer timer = new MSTimer();
    private static final Random random = new Random();
    private static final int MAIN_INVENTORY_SIZE = 36;
    private final ListSetting minDelay = new ListSetting("Min Delay", 125, 0, 1000);
    private final ListSetting delay = new ListSetting("Delay", 150, 0, 1000);
    private final ModeSetting offhandItems = new ModeSetting("Offhand Items", new String[]{"None", "Golden Apple", "Projectile", "Fishing Rod", "Block"}, "None");
    private final BooleanSetting autoArmor = new BooleanSetting("Auto Armor", true);
    private final BooleanSetting inventoryOnly = new BooleanSetting("Inventory Only", true);
    private final BooleanSetting switchSword = new BooleanSetting("Switch Sword", true);
    private final ListSetting swordSlot = new ListSetting("Sword Slot", 1, 1, 9);
    private final BooleanSetting switchBlock = new BooleanSetting("Switch Block", true);
    private final ListSetting blockSlot = new ListSetting("Block Slot", 2, 1, 9);
    private final ListSetting maxBlockSize = new ListSetting("Max Block Size", 256, 64, 512);
    private final BooleanSetting switchPickaxe = new BooleanSetting("Switch Pickaxe", true);
    private final ListSetting pickaxeSlot = new ListSetting("Pickaxe Slot", 3, 1, 9);
    private final BooleanSetting switchAxe = new BooleanSetting("Switch Axe", true);
    private final ListSetting axeSlot = new ListSetting("Axe Slot", 4, 1, 9);
    private final BooleanSetting switchBow = new BooleanSetting("Switch Bow or Crossbow", true);
    private final ListSetting bowSlot = new ListSetting("Bow Slot", 5, 1, 9);
    private final ModeSetting preferBow = new ModeSetting("Bow Priority", new String[]{"Crossbow", "Power Bow", "Punch Bow"}, "Crossbow");
    private final ListSetting maxArrowSize = new ListSetting("Max Arrow Size", 256, 64, 512);
    private final BooleanSetting switchWaterBucket = new BooleanSetting("Switch Water Bucket", true);
    private final ListSetting waterBucketSlot = new ListSetting("Water Bucket Slot", 6, 1, 9);
    private final BooleanSetting switchEnderPearl = new BooleanSetting("Switch Ender Pearl", true);
    private final ListSetting enderPearlSlot = new ListSetting("Ender Pearl Slot", 7, 1, 9);
    private final BooleanSetting switchFireball = new BooleanSetting("Switch Fireball", true);
    private final ListSetting fireballSlot = new ListSetting("Fireball Slot", 8, 1, 9);
    private final BooleanSetting switchGoldenApple = new BooleanSetting("Switch Golden Apple", true);
    private final ListSetting goldenAppleSlot = new ListSetting("Golden Apple Slot", 9, 1, 9);
    private final BooleanSetting throwItems = new BooleanSetting("Throw Items", true);
    private final ListSetting waterBucketCount = new ListSetting("Keep Water Buckets", 1, 0, 5);
    private final ListSetting lavaBucketCount = new ListSetting("Keep Lava Buckets", 1, 0, 5);
    private final BooleanSetting keepProjectile = new BooleanSetting("Keep Eggs & Snowballs", true);
    private final BooleanSetting switchProjectile = new BooleanSetting("Switch Eggs & Snowballs", false);
    private final ListSetting projectileSlot = new ListSetting("Eggs & Snowballs Slot", 9, 1, 9);
    private final ListSetting maxProjectileSize = new ListSetting("Max Eggs & Snowballs Size", 64, 16, 256);
    private final BooleanSetting switchRod = new BooleanSetting("Switch Rod", false);
    private final ListSetting rodSlot = new ListSetting("Rod Slot", 9, 1, 9);
    int noMoveTicks = 0;
    private boolean clickOffHand = false;
    private boolean inventoryOpen = false;

    public InvmanagerModule() {
        super("InvManager", Category.PLAYER);
        this.subscribeOutgoing(this::hOutgoingPacket);
        this.subscribeTick(this::hTick);
        this.values.add(this.minDelay);
        this.values.add(this.delay);
        this.values.add(this.offhandItems);
        this.values.add(this.autoArmor);
        this.values.add(this.inventoryOnly);
        this.values.add(this.switchSword);
        this.values.add(this.swordSlot);
        this.values.add(this.switchBlock);
        this.values.add(this.blockSlot);
        this.values.add(this.maxBlockSize);
        this.values.add(this.switchPickaxe);
        this.values.add(this.pickaxeSlot);
        this.values.add(this.switchAxe);
        this.values.add(this.axeSlot);
        this.values.add(this.switchBow);
        this.values.add(this.bowSlot);
        this.values.add(this.preferBow);
        this.values.add(this.maxArrowSize);
        this.values.add(this.switchWaterBucket);
        this.values.add(this.waterBucketSlot);
        this.values.add(this.switchEnderPearl);
        this.values.add(this.enderPearlSlot);
        this.values.add(this.switchFireball);
        this.values.add(this.fireballSlot);
        this.values.add(this.switchGoldenApple);
        this.values.add(this.goldenAppleSlot);
        this.values.add(this.throwItems);
        this.values.add(this.waterBucketCount);
        this.values.add(this.lavaBucketCount);
        this.values.add(this.keepProjectile);
        this.values.add(this.switchProjectile);
        this.values.add(this.projectileSlot);
        this.values.add(this.maxProjectileSize);
        this.values.add(this.switchRod);
        this.values.add(this.rodSlot);
    }

    private void hTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (ItemUtil.shouldDisableFeatures()) {
            return;
        }
        this.noMoveTicks = MoveUtil.isMoving() ? 0 : (this.noMoveTicks = this.noMoveTicks + 1);
        boolean allowMove = (Boolean)this.inventoryOnly.get() == false;
        boolean bl = allowMove;
        if (CheststealerModule.isWorking() || ((Boolean)this.inventoryOnly.get() != false ? !(mc.screen instanceof InventoryScreen) : !allowMove && this.noMoveTicks <= 1)) {
            this.clickOffHand = false;
            return;
        }
        Screen screen = mc.screen;
        if (screen instanceof AbstractContainerScreen) {
            AbstractContainerScreen container = (AbstractContainerScreen)screen;
            if (container.getMenu().containerId != mc.player.inventoryMenu.containerId) {
                return;
            }
        }
        int nextDelay = Math.max((Integer)this.minDelay.get(), (int)((double)((Integer)this.delay.get()).intValue() + random.nextGaussian() * 50.0));
        if (((Boolean)this.autoArmor.get()).booleanValue()) {
            EquipmentSlot slot;
            ItemStack stack;
            for (int i = 5; i < 9; ++i) {
                stack = mc.player.inventoryMenu.getSlot(i).getItem();
                if (stack.isEmpty() || (slot = InvmanagerModule.armorSlot(stack)) == null || !timer.delay(nextDelay) || !(ItemUtil.getBestArmorScore(slot) > ItemUtil.getProtection(stack))) continue;
                mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, i, 1, ClickType.THROW, (Player)mc.player);
                this.inventoryOpen = true;
                timer.reset();
            }
            for (int ix = 0; ix < 36; ++ix) {
                boolean isBetterItem;
                stack = mc.player.getInventory().getItem(ix);
                if (stack.isEmpty() || (slot = InvmanagerModule.armorSlot(stack)) == null) continue;
                float currentItemScore = ItemUtil.getProtection(stack);
                boolean isBestItem = ItemUtil.getBestArmorScore(slot) == currentItemScore;
                boolean bl2 = isBetterItem = ItemUtil.getCurrentArmorScore(slot) < currentItemScore;
                if (!isBestItem || !isBetterItem || !timer.delay(nextDelay)) continue;
                if (ix < 9) {
                    mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, ix + 36, 0, ClickType.QUICK_MOVE, (Player)mc.player);
                } else {
                    mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, ix, 0, ClickType.QUICK_MOVE, (Player)mc.player);
                }
                this.inventoryOpen = true;
                timer.reset();
            }
        }
        if (this.clickOffHand && timer.delay(nextDelay)) {
            mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, 45, 0, ClickType.PICKUP, (Player)mc.player);
            this.inventoryOpen = true;
            this.clickOffHand = false;
            timer.reset();
        }
        if (this.offhandItems.isMode("Golden Apple")) {
            ItemStack offHand = this.offhandStack();
            Item offHandItem = offHand.getItem();
            int egapSlot = ItemUtil.getItemSlot(Items.ENCHANTED_GOLDEN_APPLE);
            int gapSlot = ItemUtil.getItemSlot(Items.GOLDEN_APPLE);
            if (offHandItem == Items.ENCHANTED_GOLDEN_APPLE) {
                if (offHand.getCount() < offHand.getMaxStackSize() && egapSlot != -1 && timer.delay(nextDelay)) {
                    int targetSlot = egapSlot;
                    if (targetSlot < 9) {
                        mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, targetSlot + 36, 0, ClickType.PICKUP, (Player)mc.player);
                    } else {
                        mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, targetSlot, 0, ClickType.PICKUP, (Player)mc.player);
                    }
                    this.inventoryOpen = true;
                    this.clickOffHand = true;
                    timer.reset();
                }
            } else if (offHandItem == Items.GOLDEN_APPLE) {
                if (egapSlot != -1) {
                    if (timer.delay(nextDelay)) {
                        this.swapOffHand(egapSlot);
                        timer.reset();
                    }
                } else if (offHand.getCount() < offHand.getMaxStackSize() && gapSlot != -1 && timer.delay(nextDelay)) {
                    int targetSlot = gapSlot;
                    if (targetSlot < 9) {
                        mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, targetSlot + 36, 0, ClickType.PICKUP, (Player)mc.player);
                    } else {
                        mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, targetSlot, 0, ClickType.PICKUP, (Player)mc.player);
                    }
                    this.inventoryOpen = true;
                    this.clickOffHand = true;
                    timer.reset();
                }
            } else if (egapSlot != -1) {
                if (timer.delay(nextDelay)) {
                    this.swapOffHand(egapSlot);
                    timer.reset();
                }
            } else if (gapSlot != -1 && timer.delay(nextDelay)) {
                this.swapOffHand(gapSlot);
                timer.reset();
            }
        } else if (this.offhandItems.isMode("Projectile")) {
            ItemStack offHand = this.offhandStack();
            ItemStack bestProjectile = ItemUtil.getBestProjectile();
            if (bestProjectile != null) {
                int slot = ItemUtil.getItemStackSlot(bestProjectile);
                boolean shouldSwap = offHand.getItem() != Items.EGG && offHand.getItem() != Items.SNOWBALL || offHand.getCount() < bestProjectile.getCount();
                boolean bl3 = shouldSwap;
                if (shouldSwap && slot != -1 && timer.delay(nextDelay)) {
                    this.swapOffHand(slot);
                }
            }
        } else if (this.offhandItems.isMode("Fishing Rod")) {
            ItemStack offHand = this.offhandStack();
            int slotx = ItemUtil.getItemSlot(Items.FISHING_ROD);
            if (slotx != -1 && timer.delay(nextDelay) && offHand.getItem() != Items.FISHING_ROD) {
                this.swapOffHand(slotx);
            }
        } else if (this.offhandItems.isMode("Block")) {
            ItemStack offHand = this.offhandStack();
            ItemStack bestBlock = ItemUtil.getBestBlock();
            if (bestBlock != null) {
                int slotx = ItemUtil.getItemStackSlot(bestBlock);
                boolean shouldSwapx = !ItemUtil.isValidStack(offHand) || offHand.getCount() < bestBlock.getCount();
                boolean bl4 = shouldSwapx;
                if (shouldSwapx && slotx != -1 && timer.delay(nextDelay)) {
                    this.swapOffHand(slotx);
                }
            }
        }
        if (((Boolean)this.switchGoldenApple.get()).booleanValue() && !this.offhandItems.isMode("Golden Apple")) {
            int targetSlotIdx = (Integer)this.goldenAppleSlot.get() - 1;
            int egapSlot = ItemUtil.getItemSlot(Items.ENCHANTED_GOLDEN_APPLE);
            int gapSlot = ItemUtil.getItemSlot(Items.GOLDEN_APPLE);
            int bestGapSlot = egapSlot != -1 ? egapSlot : gapSlot;
            int n = bestGapSlot;
            if (bestGapSlot != -1) {
                ItemStack currentInSlot = this.stackAt(targetSlotIdx);
                ItemStack bestGapItem = this.stackAt(bestGapSlot);
                if (currentInSlot.getItem() != bestGapItem.getItem() || currentInSlot.getCount() < bestGapItem.getCount() && currentInSlot.getItem() == bestGapItem.getItem()) {
                    this.swapItem(targetSlotIdx, bestGapItem);
                }
            }
        }
        if (((Boolean)this.switchBlock.get()).booleanValue()) {
            int blockSlotIndex = (Integer)this.blockSlot.get() - 1;
            ItemStack currentBlock = this.stackAt(blockSlotIndex);
            ItemStack bestBlock = ItemUtil.getBestBlock();
            if (!(bestBlock == null || bestBlock.getCount() <= currentBlock.getCount() && ItemUtil.isValidStack(currentBlock) || this.offhandItems.isMode("Block"))) {
                this.swapItem(blockSlotIndex, bestBlock);
            }
            if ((float)ItemUtil.getBlockCountInInventory() > (float)((Integer)this.maxBlockSize.get()).intValue()) {
                this.throwItem(ItemUtil.getWorstBlock());
            }
        }
        if (((Boolean)this.switchSword.get()).booleanValue()) {
            int slotIndex = (Integer)this.swordSlot.get() - 1;
            ItemStack currentSword = mc.player.getInventory().getItem(slotIndex);
            ItemStack bestSword = ItemUtil.getBestSword();
            ItemStack bestShapeAxe = ItemUtil.getBestShapeAxe();
            if (ItemUtil.getAxeDamage(bestShapeAxe) > ItemUtil.getSwordDamage(bestSword)) {
                bestSword = bestShapeAxe;
            }
            if (bestSword != null) {
                float currentDamage = InvmanagerModule.isSword(currentSword) ? ItemUtil.getSwordDamage(currentSword) : ItemUtil.getAxeDamage(currentSword);
                float bestWeaponDamage = InvmanagerModule.isSword(bestSword) ? ItemUtil.getSwordDamage(bestSword) : ItemUtil.getAxeDamage(bestSword);
                float f = bestWeaponDamage;
                if (bestWeaponDamage > currentDamage) {
                    this.swapItem(slotIndex, bestSword);
                }
            }
        }
        if (((Boolean)this.switchPickaxe.get()).booleanValue()) {
            int slotIndex = (Integer)this.pickaxeSlot.get() - 1;
            ItemStack bestPickaxe = ItemUtil.getBestPickaxe();
            ItemStack currentPickaxe = mc.player.getInventory().getItem(slotIndex);
            if (bestPickaxe != null && InvmanagerModule.isPickaxe(bestPickaxe) && (ItemUtil.getToolScore(bestPickaxe) > ItemUtil.getToolScore(currentPickaxe) || !InvmanagerModule.isPickaxe(currentPickaxe))) {
                this.swapItem(slotIndex, bestPickaxe);
            }
        }
        if (((Boolean)this.switchAxe.get()).booleanValue()) {
            int slotIndex = (Integer)this.axeSlot.get() - 1;
            ItemStack bestAxe = ItemUtil.getBestAxe();
            ItemStack currentAxe = mc.player.getInventory().getItem(slotIndex);
            if (bestAxe != null && bestAxe.getItem() instanceof AxeItem && (ItemUtil.getToolScore(bestAxe) > ItemUtil.getToolScore(currentAxe) || !(currentAxe.getItem() instanceof AxeItem))) {
                this.swapItem(slotIndex, bestAxe);
            }
        }
        if (((Boolean)this.switchRod.get()).booleanValue() && !this.offhandItems.isMode("Fishing Rod")) {
            int slotIndex = (Integer)this.rodSlot.get() - 1;
            ItemStack bestRod = ItemUtil.getFishingRod();
            ItemStack currentRod = mc.player.getInventory().getItem(slotIndex);
            if (!(currentRod.getItem() instanceof FishingRodItem)) {
                this.swapItem(slotIndex, bestRod);
            }
        }
        if (((Boolean)this.switchBow.get()).booleanValue()) {
            float currentScore;
            float bestScore;
            ItemStack bestBow;
            int slotIndex = (Integer)this.bowSlot.get() - 1;
            ItemStack currentBow = mc.player.getInventory().getItem(slotIndex);
            if (this.preferBow.isMode("Crossbow")) {
                bestBow = ItemUtil.getBestCrossbow();
                bestScore = ItemUtil.getCrossbowScore(bestBow);
                currentScore = ItemUtil.getCrossbowScore(currentBow);
            } else if (this.preferBow.isMode("Power Bow")) {
                bestBow = ItemUtil.getBestPowerBow();
                bestScore = ItemUtil.getPowerBowScore(bestBow);
                currentScore = ItemUtil.getPowerBowScore(currentBow);
            } else {
                bestBow = ItemUtil.getBestPunchBow();
                bestScore = ItemUtil.getPunchBowScore(bestBow);
                currentScore = ItemUtil.getPunchBowScore(currentBow);
            }
            if (bestBow == null) {
                bestBow = ItemUtil.getBestCrossbow();
                bestScore = ItemUtil.getCrossbowScore(bestBow);
                currentScore = ItemUtil.getCrossbowScore(currentBow);
            }
            if (bestBow == null) {
                bestBow = ItemUtil.getBestPowerBow();
                bestScore = ItemUtil.getPowerBowScore(bestBow);
                currentScore = ItemUtil.getPowerBowScore(currentBow);
            }
            if (bestBow == null) {
                bestBow = ItemUtil.getBestPunchBow();
                bestScore = ItemUtil.getPunchBowScore(bestBow);
                currentScore = ItemUtil.getPunchBowScore(currentBow);
            }
            if (bestBow != null && bestScore > currentScore) {
                this.swapItem(slotIndex, bestBow);
            }
            if ((float)ItemUtil.getItemCount(Items.ARROW) > (float)((Integer)this.maxArrowSize.get()).intValue()) {
                this.throwItem(ItemUtil.getWorstArrow());
            }
        }
        if (((Boolean)this.switchEnderPearl.get()).booleanValue()) {
            this.swapItem((Integer)this.enderPearlSlot.get() - 1, Items.ENDER_PEARL);
        }
        if (((Boolean)this.switchWaterBucket.get()).booleanValue()) {
            this.swapItem((Integer)this.waterBucketSlot.get() - 1, Items.WATER_BUCKET);
        }
        if (((Boolean)this.switchFireball.get()).booleanValue()) {
            this.swapItem((Integer)this.fireballSlot.get() - 1, Items.FIRE_CHARGE);
        }
        if (((Boolean)this.keepProjectile.get()).booleanValue()) {
            if ((float)(ItemUtil.getItemCount(Items.EGG) + ItemUtil.getItemCount(Items.SNOWBALL)) > (float)((Integer)this.maxProjectileSize.get()).intValue()) {
                this.throwItem(ItemUtil.getWorstProjectile());
            }
            if (((Boolean)this.switchProjectile.get()).booleanValue() && !this.offhandItems.isMode("Projectile")) {
                int pSlot = (Integer)this.projectileSlot.get() - 1;
                if (ItemUtil.getItemCount(Items.EGG) > 0) {
                    this.swapItem(pSlot, Items.EGG);
                } else if (ItemUtil.getItemCount(Items.SNOWBALL) > 0) {
                    this.swapItem(pSlot, Items.SNOWBALL);
                }
            }
        }
        if (((Boolean)this.throwItems.get()).booleanValue()) {
            List<Integer> slots = IntStream.range(0, 36).boxed().collect(Collectors.toList());
            Collections.shuffle(slots);
            for (Integer slotIdx : slots) {
                ItemStack stack = mc.player.getInventory().getItem(slotIdx.intValue());
                if (stack.isEmpty() || this.isItemUseful(stack)) continue;
                this.throwItem(stack);
            }
        }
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

    private static boolean isShovel(ItemStack stack) {
        return stack.is(ItemTags.SHOVELS);
    }

    private ItemStack stackAt(int slot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || slot < 0 || slot >= 36) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = mc.player.getInventory().getItem(slot);
        return stack == null ? ItemStack.EMPTY : stack;
    }

    private void swapItem(int targetSlot, Item item) {
        int bestItemSlot;
        Minecraft mc = Minecraft.getInstance();
        ItemStack currentSlot = mc.player.getInventory().getItem(targetSlot);
        int nextDelay = Math.max((Integer)this.minDelay.get(), (int)((double)((Integer)this.delay.get()).intValue() + random.nextGaussian() * 50.0));
        if (ItemUtil.isItemValid(currentSlot) && timer.delay(nextDelay) && (bestItemSlot = ItemUtil.getItemSlot(item)) != -1) {
            ItemStack bestItemStack = mc.player.getInventory().getItem(bestItemSlot);
            if (currentSlot.getItem() != item || currentSlot.getItem() == item && currentSlot.getCount() < bestItemStack.getCount()) {
                if (bestItemSlot < 9) {
                    mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, bestItemSlot + 36, targetSlot, ClickType.SWAP, (Player)mc.player);
                } else {
                    mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, bestItemSlot, targetSlot, ClickType.SWAP, (Player)mc.player);
                }
                this.inventoryOpen = true;
                timer.reset();
            }
        }
    }

    private void swapItem(int targetSlot, ItemStack bestItem) {
        int bestItemSlot;
        Minecraft mc = Minecraft.getInstance();
        ItemStack currentSlot = mc.player.getInventory().getItem(targetSlot);
        int nextDelay = Math.max((Integer)this.minDelay.get(), (int)((double)((Integer)this.delay.get()).intValue() + random.nextGaussian() * 50.0));
        if (ItemUtil.isItemValid(currentSlot) && bestItem != currentSlot && timer.delay(nextDelay) && (bestItemSlot = ItemUtil.getItemStackSlot(bestItem)) != -1) {
            if (bestItemSlot < 9) {
                mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, bestItemSlot + 36, targetSlot, ClickType.SWAP, (Player)mc.player);
            } else {
                mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, bestItemSlot, targetSlot, ClickType.SWAP, (Player)mc.player);
            }
            this.inventoryOpen = true;
            timer.reset();
        }
    }

    private void throwItem(ItemStack item) {
        int itemSlot;
        Minecraft mc = Minecraft.getInstance();
        int nextDelay = Math.max((Integer)this.minDelay.get(), (int)((double)((Integer)this.delay.get()).intValue() + random.nextGaussian() * 50.0));
        if (ItemUtil.isItemValid(item) && timer.delay(nextDelay) && (itemSlot = ItemUtil.getItemStackSlot(item)) != -1) {
            if (itemSlot < 9) {
                mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, itemSlot + 36, 1, ClickType.THROW, (Player)mc.player);
            } else {
                mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, itemSlot, 1, ClickType.THROW, (Player)mc.player);
            }
            this.inventoryOpen = true;
            timer.reset();
        }
    }

    private boolean hOutgoingPacket(Packet<?> packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return false;
        }
        if (packet instanceof ServerboundContainerClosePacket) {
            this.inventoryOpen = false;
        }
        if (this.inventoryOpen && !((Boolean)this.inventoryOnly.get()).booleanValue()) {
            if (packet instanceof ServerboundMovePlayerPacket) {
                if (MoveUtil.isMoving()) {
                    mc.getConnection().send((Packet)new ServerboundContainerClosePacket(mc.player.inventoryMenu.containerId));
                }
            } else if (packet instanceof ServerboundUseItemOnPacket || packet instanceof ServerboundUseItemPacket || packet instanceof ServerboundInteractPacket || packet instanceof ServerboundPlayerActionPacket) {
                mc.getConnection().send((Packet)new ServerboundContainerClosePacket(mc.player.inventoryMenu.containerId));
            }
        }
        return false;
    }

    public boolean isItemUseful(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (ItemUtil.isGodItem(stack)) {
            return true;
        }
        if (stack.getDisplayName().getString().contains("\u70b9\u51fb\u4f7f\u7528")) {
            return true;
        }
        EquipmentSlot armorSlot = InvmanagerModule.armorSlot(stack);
        if (armorSlot != null) {
            float protection = ItemUtil.getProtection(stack);
            if (ItemUtil.getCurrentArmorScore(armorSlot) >= protection) {
                return false;
            }
            float bestArmor = ItemUtil.getBestArmorScore(armorSlot);
            return !(protection < bestArmor);
        }
        if (InvmanagerModule.isSword(stack)) {
            return ItemUtil.getBestSword() == stack;
        }
        if (InvmanagerModule.isPickaxe(stack)) {
            return ItemUtil.getBestPickaxe() == stack;
        }
        if (stack.getItem() instanceof AxeItem && !ItemUtil.isSharpnessAxe(stack)) {
            return ItemUtil.getBestAxe() == stack;
        }
        if (InvmanagerModule.isShovel(stack)) {
            return ItemUtil.getBestShovel() == stack;
        }
        if (stack.getItem() instanceof CrossbowItem) {
            return ItemUtil.getBestCrossbow() == stack;
        }
        if (stack.getItem() instanceof BowItem && ItemUtil.isPunchBow(stack)) {
            return ItemUtil.getBestPunchBow() == stack;
        }
        if (stack.getItem() instanceof BowItem && ItemUtil.isPowerBow(stack)) {
            return ItemUtil.getBestPowerBow() == stack;
        }
        if (stack.getItem() instanceof BowItem && ItemUtil.getItemCount(Items.BOW) > 1) {
            return false;
        }
        if (stack.getItem() == Items.WATER_BUCKET && ItemUtil.getItemCount(Items.WATER_BUCKET) > InvmanagerModule.getWaterBucketCount()) {
            return false;
        }
        if (stack.getItem() == Items.LAVA_BUCKET && ItemUtil.getItemCount(Items.LAVA_BUCKET) > InvmanagerModule.getLavaBucketCount()) {
            return false;
        }
        if (stack.getItem() instanceof FishingRodItem && ItemUtil.getItemCount(Items.FISHING_ROD) > 1) {
            return false;
        }
        if (!(stack.getItem() != Items.SNOWBALL && stack.getItem() != Items.EGG || InvmanagerModule.shouldKeepProjectile())) {
            return false;
        }
        if (stack.getItem() == Items.GOLDEN_APPLE || stack.getItem() == Items.ENCHANTED_GOLDEN_APPLE) {
            return true;
        }
        return !InvmanagerModule.isSeedItem(stack) && ItemUtil.isCommonItemUseful(stack);
    }

    public static int getWaterBucketCount() {
        InvmanagerModule m = ModuleManager.getModule(InvmanagerModule.class);
        if (m != null) {
            return (Integer)m.waterBucketCount.get();
        }
        return 1;
    }

    public static int getMaxArrowSize() {
        InvmanagerModule m = ModuleManager.getModule(InvmanagerModule.class);
        if (m != null) {
            return (Integer)m.maxArrowSize.get();
        }
        return 256;
    }

    public static int getMaxBlockSize() {
        InvmanagerModule m = ModuleManager.getModule(InvmanagerModule.class);
        if (m != null) {
            return (Integer)m.maxBlockSize.get();
        }
        return 256;
    }

    public static int getLavaBucketCount() {
        InvmanagerModule m = ModuleManager.getModule(InvmanagerModule.class);
        if (m != null) {
            return (Integer)m.lavaBucketCount.get();
        }
        return 1;
    }

    public static int getMaxProjectileSize() {
        InvmanagerModule m = ModuleManager.getModule(InvmanagerModule.class);
        if (m != null) {
            return (Integer)m.maxProjectileSize.get();
        }
        return 64;
    }

    public static boolean shouldKeepProjectile() {
        InvmanagerModule m = ModuleManager.getModule(InvmanagerModule.class);
        if (m != null) {
            return (Boolean)m.keepProjectile.get();
        }
        return true;
    }

    private void swapOffHand(int slot) {
        Minecraft mc = Minecraft.getInstance();
        if (slot < 9) {
            mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, slot + 36, 40, ClickType.SWAP, (Player)mc.player);
        } else {
            mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, slot, 40, ClickType.SWAP, (Player)mc.player);
        }
        this.inventoryOpen = true;
        timer.reset();
    }

    private ItemStack offhandStack() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = mc.player.getOffhandItem();
        return stack == null ? ItemStack.EMPTY : stack;
    }
}

