/*
 * Decompiled with CFR.
 */
package dev.openhachimi.settings;

import dev.openhachimi.settings.ModeSetting;
import java.util.Locale;
import net.minecraft.ChatFormatting;

public class ColorSetting
extends ModeSetting {
    public static final String[] NAMES = new String[]{"White", "Pink", "Aqua", "Yellow", "Green", "Blue", "Red", "Gold", "Gray", "Dark Aqua", "Dark Blue", "Dark Green", "Dark Red", "Dark Purple", "Dark Gray", "Black"};
    private static final ChatFormatting[] CODES = new ChatFormatting[]{ChatFormatting.WHITE, ChatFormatting.LIGHT_PURPLE, ChatFormatting.AQUA, ChatFormatting.YELLOW, ChatFormatting.GREEN, ChatFormatting.BLUE, ChatFormatting.RED, ChatFormatting.GOLD, ChatFormatting.GRAY, ChatFormatting.DARK_AQUA, ChatFormatting.DARK_BLUE, ChatFormatting.DARK_GREEN, ChatFormatting.DARK_RED, ChatFormatting.DARK_PURPLE, ChatFormatting.DARK_GRAY, ChatFormatting.BLACK};

    public ColorSetting(String name, String defaultMode) {
        super(name, NAMES, ColorSetting.normalized(defaultMode));
    }

    public ChatFormatting code() {
        return CODES[this.indexOfCurrent()];
    }

    @Override
    public void set(String val) {
        super.set(ColorSetting.normalized(val));
    }

    private static String normalized(String mode) {
        if (mode == null) {
            return NAMES[0];
        }
        String wanted = mode.trim().toLowerCase(Locale.ROOT).replace('_', ' ');
        for (int i = 0; i < NAMES.length; ++i) {
            if (!NAMES[i].toLowerCase(Locale.ROOT).equals(wanted)) continue;
            return NAMES[i];
        }
        if (wanted.equals("light purple")) {
            return "Pink";
        }
        if (wanted.equals("purple")) {
            return "Dark Purple";
        }
        return NAMES[0];
    }

    public char codeChar() {
        return this.code().getChar();
    }

    public boolean isDark() {
        int b;
        int g;
        int c = this.rgb();
        int r = c >> 16 & 0xFF;
        return r * 77 + (g = c >> 8 & 0xFF) * 150 + (b = c & 0xFF) * 29 >> 8 < 96;
    }

    public int rgb() {
        Integer color = this.code().getColor();
        return color == null ? 0xFFFFFF : color & 0xFFFFFF;
    }

    private int indexOfCurrent() {
        String current = this.getDisplay();
        for (int i = 0; i < NAMES.length; ++i) {
            if (!NAMES[i].equals(current)) continue;
            return i;
        }
        return 0;
    }
}

