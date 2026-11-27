/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.AntibotModule;
import dev.openhachimi.modules.AntinickModule;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.NicknameModule;
import dev.openhachimi.modules.TeamsModule;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.utils.W2SUtil;
import dev.openhachimi.utils.render.font.FontManager;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;

public class NametagsModule
extends Module {
    public static NametagsModule instance;
    private final BooleanSetting showTeam = new BooleanSetting("Show Team", true);
    private final BooleanSetting showBots = new BooleanSetting("Show Bots", true);
    private final BooleanSetting showArmor = new BooleanSetting("Show Armor", true);
    private final BooleanSetting showHealth = new BooleanSetting("Show Health", true);
    private final Map<Player, Integer> aimTicks = new HashMap<Player, Integer>();
    private final Map<Player, Float> animationMap = new HashMap<Player, Float>();
    private final Map<Player, Vector2f> projectedPositions = new HashMap<Player, Vector2f>();

    public NametagsModule() {
        super("NameTags", Category.RENDER);
        this.subscribeRender2D(this::hRender2D);
        this.subscribeRender3D(this::hRender3D);
        this.subscribeTick(this::hTick);
        instance = this;
        this.values.add(this.showTeam);
        this.values.add(this.showBots);
        this.values.add(this.showArmor);
        this.values.add(this.showHealth);
    }

    private void hTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        Entity crosshairTarget = mc.crosshairPickEntity;
        for (Player p : mc.level.players()) {
            if (p == mc.player) continue;
            int ticks = this.aimTicks.getOrDefault(p, 0);
            if (p == crosshairTarget) {
                if (ticks < 10) {
                    ++ticks;
                }
            } else if (ticks > 0) {
                --ticks;
            }
            this.aimTicks.put(p, ticks);
            float targetAnim = ticks >= 10 ? 13.0f : 0.0f;
            float currentAnim = this.animationMap.getOrDefault(p, Float.valueOf(0.0f)).floatValue();
            currentAnim = Mth.lerp((float)0.2f, (float)currentAnim, (float)targetAnim);
            this.animationMap.put(p, Float.valueOf(currentAnim));
        }
    }

    private void hRender3D() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        W2SUtil.updateMatrices();
        this.projectedPositions.clear();
        float pTicks = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (Player p : mc.level.players()) {
            double z;
            double y;
            double x;
            Vector2f pos;
            if (p == mc.player || TeamsModule.isSameTeam((Entity)p) && !((Boolean)this.showTeam.get()).booleanValue() || AntibotModule.isBot((Entity)p) && !((Boolean)this.showBots.get()).booleanValue() || (pos = W2SUtil.project(x = Mth.lerp((double)pTicks, (double)p.xo, (double)p.getX()), y = Mth.lerp((double)pTicks, (double)p.yo, (double)p.getY()) + (double)p.getBbHeight() + 0.25, z = Mth.lerp((double)pTicks, (double)p.zo, (double)p.getZ()))) == null) continue;
            this.projectedPositions.put(p, pos);
        }
    }

    private void hRender2D(GuiGraphics graphics, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        for (Map.Entry<Player, Vector2f> entry : this.projectedPositions.entrySet()) {
            this.renderNameTag(graphics, entry.getKey(), entry.getValue().x, entry.getValue().y);
        }
    }

    private String toLegacy(Component component) {
        final StringBuilder sb = new StringBuilder();
        component.visit((FormattedText.StyledContentConsumer)new FormattedText.StyledContentConsumer<Object>(){

            public Optional<Object> accept(Style style, String text) {
                TextColor color = style.getColor();
                if (color != null) {
                    for (ChatFormatting cf : ChatFormatting.values()) {
                        if (cf.getColor() == null || cf.getColor().intValue() != color.getValue()) continue;
                        sb.append("\u00a7").append(cf.getChar());
                        break;
                    }
                }
                if (style.isBold()) {
                    sb.append("\u00a7l");
                }
                if (style.isItalic()) {
                    sb.append("\u00a7o");
                }
                if (style.isUnderlined()) {
                    sb.append("\u00a7n");
                }
                if (style.isStrikethrough()) {
                    sb.append("\u00a7m");
                }
                if (style.isObfuscated()) {
                    sb.append("\u00a7k");
                }
                sb.append(text);
                sb.append("\u00a7r");
                return Optional.empty();
            }
        }, Style.EMPTY);
        return sb.toString().replace("\u00a7r\u00a7r", "\u00a7r");
    }

    public static boolean isRenderingNameTag(Entity entity) {
        return instance != null && NametagsModule.instance.enabled && entity instanceof Player && NametagsModule.instance.projectedPositions.containsKey((Player)entity);
    }

    private void renderNameTag(GuiGraphics graphics, Player player, float x, float y) {
        Minecraft mc = Minecraft.getInstance();
        dev.openhachimi.utils.render.font.Font font = FontManager.regular;
        Component nameComp = player.getDisplayName();
        if (player == mc.player) {
            nameComp = NicknameModule.rewrite(nameComp);
        }
        String displayName = this.toLegacy(nameComp);
        String prefix = "";
        if (AntinickModule.isNicked(player)) {
            prefix = prefix + "\u00a7d[Nick] \u00a7f| ";
        }
        if (TeamsModule.isSameTeam((Entity)player)) {
            prefix = prefix + "\u00a7aTeam \u00a7f| ";
        }
        if (AntibotModule.isBot((Entity)player)) {
            prefix = prefix + "\u00a7cBot \u00a7f| ";
        }
        displayName = prefix + displayName;
        if (AntinickModule.isNicked(player)) {
            displayName = displayName + " \u00a7b(" + AntinickModule.getRealName(player) + ")\u00a7r";
        }
        float health = player.getHealth();
        float absorption = player.getAbsorptionAmount();
        if (((Boolean)this.showHealth.get()).booleanValue()) {
            displayName = absorption > 0.0f ? displayName + "\u00a7f | " + Math.round(health) + "+" + Math.round(absorption) + "HP" : displayName + "\u00a7f | " + Math.round(health) + "HP";
        }
        float f = font.getHeight();
        Objects.requireNonNull(mc.font);
        float vanillaScale = Math.max(0.01f, f / (float)Math.max(1, 9));
        float textWidth = this.getMixedStringWidth(font, mc.font, displayName, vanillaScale);
        float addon = this.animationMap.getOrDefault(player, Float.valueOf(0.0f)).floatValue();
        float itemScale = 1.75f;
        ArrayList<ItemStack> items = new ArrayList<ItemStack>();
        if (((Boolean)this.showArmor.get()).booleanValue()) {
            items.add(player.getMainHandItem());
            items.add(player.getItemBySlot(EquipmentSlot.HEAD));
            items.add(player.getItemBySlot(EquipmentSlot.CHEST));
            items.add(player.getItemBySlot(EquipmentSlot.LEGS));
            items.add(player.getItemBySlot(EquipmentSlot.FEET));
        }
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.translate(0.0f, -2.5f);
        pose.scale(0.5f, 0.5f);
        float fontHeight = font.getHeight();
        if (fontHeight < 9.0f) {
            fontHeight = 9.0f;
        }
        float drawY = -fontHeight - 4.0f - addon;
        if (((Boolean)this.showArmor.get()).booleanValue()) {
            int itemCount = 0;
            for (ItemStack stack : items) {
                if (stack.isEmpty()) continue;
                ++itemCount;
            }
            if (itemCount > 0) {
                float itemSize = 16.0f * itemScale;
                float itemGap = 4.0f;
                float totalW = (float)itemCount * itemSize + (float)(itemCount - 1) * itemGap;
                float itemX = -totalW / 2.0f;
                float itemY = drawY - itemSize - 4.0f;
                for (ItemStack stack : items) {
                    if (!stack.isEmpty() && !(stack.getItem() instanceof BlockItem)) {
                        pose.pushMatrix();
                        pose.translate(itemX, itemY);
                        pose.scale(itemScale, itemScale);
                        graphics.renderItem(stack, 0, 0);
                        pose.popMatrix();
                    }
                    if (stack.isEmpty()) continue;
                    itemX += itemSize + itemGap;
                }
            }
        }
        int bgX1 = (int)(-textWidth / 2.0f - 4.0f);
        int bgY1 = (int)drawY;
        int bgX2 = (int)(textWidth / 2.0f + 4.0f);
        int bgY2 = (int)(-addon + 2.0f);
        graphics.fill(bgX1, bgY1, bgX2, bgY2, new Color(0, 0, 0, 190).getRGB());
        float textX = -textWidth / 2.0f;
        this.drawMixedString(graphics, font, mc.font, displayName, textX, drawY + 3.0f, vanillaScale);
        pose.popMatrix();
    }

    private boolean isIconCodePoint(int codePoint) {
        if (Character.isSupplementaryCodePoint(codePoint)) {
            return true;
        }
        if (codePoint >= 57344 && codePoint <= 63743) {
            return true;
        }
        if (codePoint >= 983040 && codePoint <= 1048573) {
            return true;
        }
        if (codePoint >= 0x100000 && codePoint <= 1114109) {
            return true;
        }
        if (codePoint >= 8192 && codePoint <= 8303) {
            return true;
        }
        if (codePoint >= 8592 && codePoint <= 8703) {
            return true;
        }
        if (codePoint >= 8960 && codePoint <= 9215) {
            return true;
        }
        if (codePoint >= 9312 && codePoint <= 9471) {
            return true;
        }
        if (codePoint >= 9472 && codePoint <= 9599) {
            return true;
        }
        if (codePoint >= 9728 && codePoint <= 10175) {
            return true;
        }
        if (codePoint >= 10496 && codePoint <= 11263) {
            return true;
        }
        if (codePoint >= 11776 && codePoint <= 11903) {
            return true;
        }
        if (codePoint >= 65024 && codePoint <= 65039) {
            return true;
        }
        return codePoint >= 65520 && codePoint <= 65535;
    }

    private float drawMixedString(GuiGraphics graphics, dev.openhachimi.utils.render.font.Font font, Font vanilla, String text, float x, float y, float vanillaScale) {
        float cursor = x;
        StringBuilder customRun = new StringBuilder();
        StringBuilder vanillaRun = new StringBuilder();
        int i = 0;
        String currentColor = "";
        while (i < text.length()) {
            int cp = text.codePointAt(i);
            int charCount = Character.charCount(cp);
            if (cp == 167 && i + 1 < text.length()) {
                currentColor = "\u00a7" + text.charAt(i + 1);
                customRun.appendCodePoint(cp).appendCodePoint(text.codePointAt(i + 1));
                i += 2;
                continue;
            }
            if (this.isIconCodePoint(cp)) {
                if (customRun.length() > 0) {
                    font.drawString(graphics, customRun.toString(), cursor, y, -1, false);
                    cursor += (float)font.getStringWidth(customRun.toString());
                    customRun.setLength(0);
                }
                vanillaRun.appendCodePoint(cp);
            } else {
                if (vanillaRun.length() > 0) {
                    graphics.pose().pushMatrix();
                    graphics.pose().translate(cursor, y + 1.0f);
                    graphics.pose().scale(vanillaScale, vanillaScale);
                    graphics.drawString(vanilla, currentColor + vanillaRun.toString(), 0, 0, -1, false);
                    graphics.pose().popMatrix();
                    cursor += (float)vanilla.width(currentColor + vanillaRun.toString()) * vanillaScale;
                    vanillaRun.setLength(0);
                }
                customRun.appendCodePoint(cp);
            }
            i += charCount;
        }
        if (customRun.length() > 0) {
            font.drawString(graphics, customRun.toString(), cursor, y, -1, false);
            cursor += (float)font.getStringWidth(customRun.toString());
        }
        if (vanillaRun.length() > 0) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(cursor, y + 1.0f);
            graphics.pose().scale(vanillaScale, vanillaScale);
            graphics.drawString(vanilla, currentColor + vanillaRun.toString(), 0, 0, -1, false);
            graphics.pose().popMatrix();
            cursor += (float)vanilla.width(currentColor + vanillaRun.toString()) * vanillaScale;
        }
        return cursor;
    }

    private float getMixedStringWidth(dev.openhachimi.utils.render.font.Font font, Font vanilla, String text, float vanillaScale) {
        float width = 0.0f;
        StringBuilder customRun = new StringBuilder();
        StringBuilder vanillaRun = new StringBuilder();
        int i = 0;
        String currentColor = "";
        while (i < text.length()) {
            int cp = text.codePointAt(i);
            int charCount = Character.charCount(cp);
            if (cp == 167 && i + 1 < text.length()) {
                currentColor = "\u00a7" + text.charAt(i + 1);
                customRun.appendCodePoint(cp).appendCodePoint(text.codePointAt(i + 1));
                i += 2;
                continue;
            }
            if (this.isIconCodePoint(cp)) {
                if (customRun.length() > 0) {
                    width += (float)font.getStringWidth(customRun.toString());
                    customRun.setLength(0);
                }
                vanillaRun.appendCodePoint(cp);
            } else {
                if (vanillaRun.length() > 0) {
                    width += (float)vanilla.width(currentColor + vanillaRun.toString()) * vanillaScale;
                    vanillaRun.setLength(0);
                }
                customRun.appendCodePoint(cp);
            }
            i += charCount;
        }
        if (customRun.length() > 0) {
            width += (float)font.getStringWidth(customRun.toString());
        }
        if (vanillaRun.length() > 0) {
            width += (float)vanilla.width(currentColor + vanillaRun.toString()) * vanillaScale;
        }
        return width;
    }
}

