/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.settings.ModeSetting;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;

public class TeamsModule
extends Module {
    public ModeSetting mode = new ModeSetting("Mode", new String[]{"Scoreboard", "Color", "Name"}, "Scoreboard");

    public TeamsModule() {
        super("Teams", Category.MISC);
        this.values.add(this.mode);
    }

    public static boolean isSameTeam(Entity entity) {
        TeamsModule teams = ModuleManager.getModule(TeamsModule.class);
        Minecraft mc = Minecraft.getInstance();
        if (teams == null || !teams.enabled || mc.player == null) {
            return false;
        }
        if (!(entity instanceof Player) || entity == mc.player) {
            return false;
        }
        if (teams.mode.isMode("Color")) {
            int c1 = TeamsModule.getColor(entity);
            int c2 = TeamsModule.getColor((Entity)mc.player);
            if (c1 == 0xFFFFFF && c2 == 0xFFFFFF) {
                return false;
            }
            return c1 == c2;
        }
        if (teams.mode.isMode("Name")) {
            String selfName = TeamsModule.stripFormatting(mc.player.getDisplayName().getString());
            String otherName = TeamsModule.stripFormatting(entity.getDisplayName().getString());
            if (selfName.length() < 2 || otherName.length() < 2) {
                return false;
            }
            return otherName.regionMatches(true, 0, selfName, 0, 2);
        }
        String otherTeam = TeamsModule.getTeam(entity);
        String selfTeam = TeamsModule.getTeam((Entity)mc.player);
        if (otherTeam == null || selfTeam == null) {
            return false;
        }
        return Objects.equals(otherTeam, selfTeam);
    }

    private static int getColor(Entity entity) {
        int teamColor = entity.getTeamColor();
        if (teamColor != 0xFFFFFF) {
            return teamColor;
        }
        Component display = entity.getDisplayName();
        if (display != null) {
            TextColor styleColor = display.getStyle().getColor();
            if (styleColor != null) {
                return styleColor.getValue();
            }
            for (Component sibling : display.getSiblings()) {
                TextColor siblingColor = sibling.getStyle().getColor();
                if (siblingColor == null) continue;
                return siblingColor.getValue();
            }
        }
        return 0xFFFFFF;
    }

    public static String getTeam(Entity entity) {
        if (entity == null) {
            return null;
        }
        PlayerTeam direct = entity.getTeam();
        if (direct != null) {
            return direct.getName();
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) {
            return null;
        }
        PlayerInfo playerInfo = mc.getConnection().getPlayerInfo(entity.getUUID());
        if (playerInfo == null || playerInfo.getTeam() == null) {
            return null;
        }
        return playerInfo.getTeam().getName();
    }

    private static String stripFormatting(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); ++i) {
            char c = text.charAt(i);
            if (c == '\u00a7' && i + 1 < text.length()) {
                ++i;
                continue;
            }
            sb.append(c);
        }
        return sb.toString().trim();
    }
}

