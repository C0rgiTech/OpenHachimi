/*
 * Decompiled with CFR.
 */
package dev.openhachimi.command;

import com.mojang.blaze3d.platform.InputConstants;
import dev.openhachimi.config.ConfigLoadManager;
import dev.openhachimi.config.ConfigManager;
import dev.openhachimi.hud.Notifications;
import dev.openhachimi.modules.ClickguiModule;
import dev.openhachimi.modules.FriendModule;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.modules.NotificationModule;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ListSetting;
import dev.openhachimi.settings.ModeSetting;
import dev.openhachimi.settings.NumberSetting;
import dev.openhachimi.settings.Setting;
import dev.openhachimi.utils.ClickGUIRenderHelper;
import java.awt.Desktop;
import java.io.File;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public final class CommandManager {
    private static final String[] ROOTS = new String[]{".config", ".cfg"};
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private static final int LIST_SHOWN = 8;
    private static final String[] SHORTHANDS = new String[]{".set", ".put", ".cfg", ".theme", ".save", ".load", ".list"};
    // The dumped bytecode never assigns or reads this field; preserve its JVM default value.
    private static final String PRESET_NAMES = null;

    private CommandManager() {
    }

    private static String size(long bytes) {
        if (bytes < 1024L) {
            return bytes + "B";
        }
        return String.format(Locale.ROOT, "%.1fKB", (double)bytes / 1024.0);
    }

    private static void notify(String text, Notifications.NotificationType type) {
        try {
            Notifications.showForced(text, type);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static void notify(String text) {
        CommandManager.notify(text, Notifications.NotificationType.NOTIFY);
    }

    private static void load(String name) {
        if (name == null) {
            CommandManager.warn("Usage: .config load <name>");
            return;
        }
        if (!ConfigManager.isValidName(name)) {
            CommandManager.warn("Invalid name \"" + name + "\"");
            return;
        }
        if (!ConfigManager.fileFor(name).exists()) {
            CommandManager.warn("Profile \"" + name + "\" not found - .config list");
            return;
        }
        ConfigLoadManager.getInstance().loadConfig(name);
        CommandManager.notify("Loaded profile \"" + name + "\"");
    }

    public static boolean matches(String message) {
        if (message == null) {
            return false;
        }
        String trimmed = message.trim();
        if (trimmed.equals(".friend") || trimmed.startsWith(".friend ")) {
            return true;
        }
        for (String root : ROOTS) {
            if (!trimmed.equals(root) && !trimmed.startsWith(root + " ")) continue;
            return true;
        }
        for (String prefix : SHORTHANDS) {
            if (!trimmed.equals(prefix) && !trimmed.startsWith(prefix + " ")) continue;
            return true;
        }
        return false;
    }

    private static String join(String[] parts, int from, int toExclusive) {
        StringBuilder sb = new StringBuilder(32);
        for (int i = from; i < toExclusive; ++i) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(parts[i]);
        }
        return sb.toString();
    }

    private static boolean apply(Setting<?> property, String raw) {
        if (property instanceof BooleanSetting) {
            Boolean parsed = CommandManager.parseBool(raw);
            if (parsed == null) {
                return false;
            }
            ((BooleanSetting)property).set(parsed);
            return true;
        }
        if (property instanceof ModeSetting) {
            return ((ModeSetting)property).setIgnoreCase(raw);
        }
        if (property instanceof ListSetting) {
            Integer parsed = CommandManager.parseNumber(raw);
            if (parsed == null) {
                return false;
            }
            ((ListSetting)property).setUnchecked(parsed);
            return true;
        }
        if (property instanceof NumberSetting) {
            try {
                float parsed = Float.parseFloat(raw.trim());
                ((NumberSetting)property).setUnchecked(Float.valueOf(parsed));
                return true;
            }
            catch (NumberFormatException ignored) {
                return false;
            }
        }
        return false;
    }

    private static void list() {
        List<String> names = ConfigManager.listNames();
        if (names.isEmpty()) {
            CommandManager.notify("No profiles yet - .config save <name>");
            return;
        }
        String current = ConfigLoadManager.getInstance().getCurrentConfig();
        StringBuilder sb = new StringBuilder(64);
        sb.append("Profiles (").append(names.size()).append("): ");
        int shown = Math.min(names.size(), 8);
        for (int i = 0; i < shown; ++i) {
            String n;
            if (i > 0) {
                sb.append(", ");
            }
            if ((n = names.get(i)).equalsIgnoreCase(current)) {
                sb.append('*');
            }
            sb.append(n);
        }
        if (names.size() > shown) {
            sb.append(" +").append(names.size() - shown).append(" more");
        }
        CommandManager.notify(sb.toString());
    }

    private static void info() {
        ConfigLoadManager registry = ConfigLoadManager.getInstance();
        String current = registry.getCurrentConfig();
        File file = ConfigManager.fileFor(current);
        int enabled = 0;
        for (Module module : ModuleManager.modules) {
            if (!module.enabled) continue;
            ++enabled;
        }
        String tail = file.exists() ? CommandManager.size(file.length()) + " - " + CommandManager.stamp(file.lastModified()) : "not written yet";
        CommandManager.notify(current + " - " + tail + " - " + enabled + "/" + ModuleManager.modules.size() + " on");
    }

    private static void set(String message) {
        String prop;
        Setting<?> found;
        Module candidate;
        int first;
        String[] parts = message.trim().split("\\s+");
        for (first = 1; first < parts.length && !parts[first].equalsIgnoreCase("set") && !parts[first].equalsIgnoreCase("put"); ++first) {
        }
        if (first >= parts.length) {
            CommandManager.warn("Usage: .config set <module> <property> <value>");
            return;
        }
        String[] rest = new String[parts.length - first - 1];
        System.arraycopy(parts, first + 1, rest, 0, rest.length);
        if (rest.length < 2) {
            CommandManager.warn("Usage: .set <module> <property> <value>  (or .set <property> <value>)");
            return;
        }
        String value = rest[rest.length - 1];
        Module module = null;
        Setting<?> property = null;
        if (rest.length >= 3 && (candidate = ModuleManager.getModule(rest[0])) != null && (found = CommandManager.findSetting(candidate, prop = CommandManager.join(rest, 1, rest.length - 1))) != null) {
            module = candidate;
            property = found;
        }
        if (property == null) {
            String prop2 = CommandManager.join(rest, 0, rest.length - 1);
            for (Module candidate2 : ModuleManager.modules) {
                Setting<?> found2 = CommandManager.findSetting(candidate2, prop2);
                if (found2 == null) continue;
                if (property != null) {
                    CommandManager.warn("\"" + prop2 + "\" is ambiguous, prefix the module");
                    return;
                }
                module = candidate2;
                property = found2;
            }
        }
        if (module == null || property == null) {
            CommandManager.warn("No such setting; try .list");
            return;
        }
        if (!CommandManager.apply(property, value)) {
            if (property instanceof ModeSetting) {
                CommandManager.warn("Unknown value - " + ((ModeSetting)property).getModeList());
            } else if (property instanceof BooleanSetting) {
                CommandManager.warn("Expected true / false");
            } else {
                CommandManager.warn("Bad number \"" + value + "\"");
            }
            return;
        }
        ConfigLoadManager.getInstance().saveConfig();
        CommandManager.notify(property.name + " = " + property.getDisplay());
    }

    public static void execute(String message) {
        String[] parts;
        String trimmed = message == null ? "" : message.trim();
        String[] stringArray = parts = trimmed.isEmpty() ? new String[]{} : trimmed.split("\\s+");
        if (parts.length >= 1 && ".friend".equalsIgnoreCase(parts[0])) {
            CommandManager.friend(parts);
            return;
        }
        String sub = parts.length >= 2 ? parts[1].toLowerCase(Locale.ROOT) : "help";
        String arg = parts.length >= 3 ? parts[2] : null;
        switch (sub) {
            case "save": {
                CommandManager.save(arg);
                break;
            }
            case "load": {
                CommandManager.load(arg);
                break;
            }
            case "list": {
                CommandManager.list();
                break;
            }
            case "delete": 
            case "del": 
            case "remove": 
            case "rm": {
                CommandManager.delete(arg);
                break;
            }
            case "info": 
            case "status": {
                CommandManager.info();
                break;
            }
            case "reload": {
                CommandManager.reload();
                break;
            }
            case "theme": 
            case "style": {
                CommandManager.theme(arg);
                break;
            }
            case "set": 
            case "put": {
                CommandManager.set(trimmed);
                break;
            }
            case "preset": 
            case "style+": {
                CommandManager.preset(arg);
                break;
            }
            case "dir": 
            case "path": {
                CommandManager.dir();
                break;
            }
            case "open": 
            case "folder": {
                CommandManager.open();
                break;
            }
            case "bind": 
            case "key": {
                CommandManager.bind(parts.length >= 3 ? parts[2] : null, parts.length >= 4 ? parts[3] : null);
                break;
            }
            default: {
                CommandManager.help();
            }
        }
    }

    private static void save(String name) {
        if (name == null) {
            CommandManager.warn("Usage: .config save <name>");
            return;
        }
        if (!ConfigManager.isValidName(name)) {
            CommandManager.warn("Invalid name \"" + name + "\" - 1-32 chars, no spaces or \\ / : * ? \" < > |");
            return;
        }
        boolean existed = ConfigManager.fileFor(name).exists();
        ConfigLoadManager.getInstance().saveConfig(name);
        CommandManager.notify((existed ? "Overwrote profile \"" : "Saved profile \"") + name + "\"");
    }

    private static void open() {
        File dir = ConfigManager.resolveConfigDir();
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(dir);
                CommandManager.notify("Opened: " + dir.getAbsolutePath());
                return;
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        CommandManager.warn("Open manually: " + dir.getAbsolutePath());
    }

    private static void delete(String name) {
        if (name == null) {
            CommandManager.warn("Usage: .config delete <name>");
            return;
        }
        if (!ConfigManager.isValidName(name)) {
            CommandManager.warn("Invalid name \"" + name + "\"");
            return;
        }
        if (name.equalsIgnoreCase(ConfigLoadManager.getInstance().getCurrentConfig())) {
            CommandManager.warn("\"" + name + "\" is in use - load another profile first");
            return;
        }
        File file = ConfigManager.fileFor(name);
        if (!file.exists()) {
            CommandManager.warn("Profile \"" + name + "\" not found");
            return;
        }
        if (file.delete()) {
            CommandManager.notify("Deleted profile \"" + name + "\"");
        } else {
            CommandManager.warn("Could not delete \"" + name + "\"");
        }
    }

    private static void dir() {
        CommandManager.notify(ConfigManager.resolveConfigDir().getAbsolutePath());
    }

    private static void warn(String text) {
        CommandManager.notify(text, Notifications.NotificationType.WARNING);
    }

    private static void bind(String moduleName, String keyName) {
        if (moduleName == null || keyName == null) {
            CommandManager.warn("Usage: .bind <module> <key>   e.g. .bind clickgui Y");
            return;
        }
        String needle = moduleName.replace(" ", "").toLowerCase(Locale.ROOT);
        Module target = null;
        for (Module module : ModuleManager.modules) {
            if (module.name == null || !module.name.replace(" ", "").toLowerCase(Locale.ROOT).equals(needle)) continue;
            target = module;
            break;
        }
        if (target == null) {
            CommandManager.warn("Module not found: " + moduleName);
            return;
        }
        int code = CommandManager.parseKey(keyName);
        if (code < 0) {
            CommandManager.warn("Unknown key: " + keyName);
            return;
        }
        target.key = code;
        try {
            ConfigLoadManager.getInstance().saveConfig();
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        CommandManager.warn(target.name + " bound to " + keyName.toUpperCase(Locale.ROOT));
    }

    private static Integer parseNumber(String raw) {
        if (raw == null) {
            return null;
        }
        String v = raw.trim();
        try {
            if (v.startsWith("#")) {
                return Integer.parseInt(v.substring(1), 16);
            }
            if (v.length() > 2 && (v.startsWith("0x") || v.startsWith("0X"))) {
                return (int)Long.parseLong(v.substring(2), 16);
            }
            return Integer.parseInt(v);
        }
        catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static String stamp(long millis) {
        if (millis <= 0L) {
            return "--";
        }
        return STAMP.format(Instant.ofEpochMilli(millis));
    }

    private static void reload() {
        ConfigLoadManager registry = ConfigLoadManager.getInstance();
        String current = registry.getCurrentConfig();
        if (!ConfigManager.fileFor(current).exists()) {
            CommandManager.warn("Profile \"" + current + "\" has no file on disk yet");
            return;
        }
        registry.loadConfig(current);
        CommandManager.notify("Reloaded profile \"" + current + "\"");
    }

    private static void preset(String name) {
        Module module = ModuleManager.getModule("Notification");
        if (!(module instanceof NotificationModule)) {
            CommandManager.warn("Notification module not available");
            return;
        }
        NotificationModule cfg = (NotificationModule)module;
        if (name == null) {
            CommandManager.notify("Presets: pink / rose / glass / default");
            return;
        }
        switch (name.trim().toLowerCase(Locale.ROOT)) {
            case "pink": {
                CommandManager.applyPink(cfg);
                break;
            }
            case "rose": {
                CommandManager.applyRose(cfg);
                break;
            }
            case "glass": {
                CommandManager.applyGlass(cfg);
                break;
            }
            case "default": {
                for (Setting value : cfg.values) {
                    value.reset();
                }
                break;
            }
            default: {
                CommandManager.warn("Unknown preset \"" + name + "\" - " + "pink / rose / glass / default");
                return;
            }
        }
        ConfigLoadManager.getInstance().saveConfig();
        CommandManager.notify("Preset: " + name.trim().toLowerCase(Locale.ROOT));
    }

    private static void help() {
        CommandManager.notify("save / load / list / delete / info / reload / theme / set / preset / dir / open");
    }

    private static int parseKey(String name) {
        if (name == null) {
            return -1;
        }
        String raw = name.trim().toLowerCase(Locale.ROOT);
        if (raw.isEmpty()) {
            return -1;
        }
        switch (raw) {
            case "ins": {
                raw = "insert";
                break;
            }
            case "del": {
                raw = "delete";
                break;
            }
            case "pgup": {
                raw = "page.up";
                break;
            }
            case "pgdn": {
                raw = "page.down";
                break;
            }
            case "esc": {
                raw = "escape";
                break;
            }
            case "ret": {
                raw = "enter";
                break;
            }
            case "lshift": {
                raw = "left.shift";
                break;
            }
            case "rshift": {
                raw = "right.shift";
                break;
            }
            case "lctrl": {
                raw = "left.control";
                break;
            }
            case "rctrl": {
                raw = "right.control";
                break;
            }
            case "lalt": {
                raw = "left.alt";
                break;
            }
            case "ralt": {
                raw = "right.alt";
                break;
            }
        }
        try {
            InputConstants.Key key = InputConstants.getKey((String)("key.keyboard." + raw));
            if (key == null) {
                return -1;
            }
            int value = key.getValue();
            return value <= 0 ? -1 : value;
        }
        catch (Throwable t) {
            return -1;
        }
    }

    private static void theme(String arg) {
        Module module = ModuleManager.getModule("ClickGui");
        if (!(module instanceof ClickguiModule)) {
            CommandManager.warn("ClickGui module not available");
            return;
        }
        ClickguiModule clickGui = (ClickguiModule)module;
        if (arg == null) {
            clickGui.theme.next();
        } else {
            String canonical = CommandManager.canonicalTheme(arg);
            if (canonical == null) {
                CommandManager.warn("Unknown theme \"" + arg + "\" - " + CommandManager.themeList());
                return;
            }
            clickGui.theme.set(canonical);
        }
        ConfigLoadManager.getInstance().saveConfig();
        CommandManager.notify("ClickGui theme: " + clickGui.theme.getDisplay());
    }

    private static void applyPink(NotificationModule cfg) {
        cfg.backgroundTop.set(3873331);
        cfg.backgroundBottom.set(1838618);
        cfg.backgroundAlpha.set(150);
        cfg.rectangleCustom.set(true);
        cfg.rectangleColor.set(16732099);
        cfg.borderColor.set(16743129);
        cfg.borderAlpha.set(70);
        cfg.shadowAlpha.set(45);
        cfg.titleColor.set(16743129);
        cfg.textColor.set(15972314);
        cfg.textAlpha.set(235);
        cfg.toggleNotify.set(true);
    }

    private static void applyGlass(NotificationModule cfg) {
        cfg.backgroundTop.set(3947586);
        cfg.backgroundBottom.set(0x1E1E22);
        cfg.backgroundAlpha.set(165);
        cfg.rectangleCustom.set(false);
        cfg.borderColor.set(0xFFFFFF);
        cfg.borderAlpha.set(80);
        cfg.shadowAlpha.set(30);
        cfg.titleColor.set(0xF7F7FA);
        cfg.textColor.set(13224402);
        cfg.textAlpha.set(210);
        cfg.toggleNotify.set(true);
    }

    private static void applyRose(NotificationModule cfg) {
        cfg.backgroundTop.set(4857662);
        cfg.backgroundBottom.set(2231836);
        cfg.backgroundAlpha.set(185);
        cfg.rectangleCustom.set(true);
        cfg.rectangleColor.set(16732099);
        cfg.borderColor.set(16751584);
        cfg.borderAlpha.set(70);
        cfg.shadowAlpha.set(35);
        cfg.titleColor.set(16769523);
        cfg.textColor.set(15774685);
        cfg.textAlpha.set(215);
        cfg.toggleNotify.set(true);
    }

    private static Boolean parseBool(String raw) {
        if (raw == null) {
            return null;
        }
        String v = raw.trim().toLowerCase(Locale.ROOT);
        if (v.equals("true") || v.equals("on") || v.equals("yes") || v.equals("1")) {
            return Boolean.TRUE;
        }
        if (v.equals("false") || v.equals("off") || v.equals("no") || v.equals("0")) {
            return Boolean.FALSE;
        }
        return null;
    }

    private static String themeList() {
        StringBuilder sb = new StringBuilder(48);
        for (int i = 0; i < ClickGUIRenderHelper.THEMES.length; ++i) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(ClickGUIRenderHelper.THEMES[i]);
        }
        return sb.toString();
    }

    private static void friend(String[] parts) {
        String name;
        String sub = parts.length >= 2 ? parts[1].toLowerCase(Locale.ROOT) : "";
        String string = name = parts.length >= 3 ? parts[2] : "";
        if ("add".equals(sub)) {
            if (name.isEmpty()) {
                CommandManager.warn("Usage: .friend add <name>");
                return;
            }
            if (FriendModule.addName(name)) {
                ConfigLoadManager.getInstance().saveConfig();
                CommandManager.notify("Friend added: " + name);
            } else {
                CommandManager.warn("Already in friend list: " + name);
            }
            return;
        }
        if ("remove".equals(sub) || "rm".equals(sub) || "del".equals(sub)) {
            if (name.isEmpty()) {
                CommandManager.warn("Usage: .friend remove <name>");
                return;
            }
            if (FriendModule.removeName(name)) {
                ConfigLoadManager.getInstance().saveConfig();
                CommandManager.notify("Friend removed: " + name);
            } else {
                CommandManager.warn("Not in friend list: " + name);
            }
            return;
        }
        if ("list".equals(sub)) {
            String names = FriendModule.namesJoined();
            CommandManager.notify(names.isEmpty() ? "Friend list is empty" : "Friends: " + names);
            return;
        }
        CommandManager.warn("Usage: .friend add|remove|list <name>");
    }

    private static String canonicalTheme(String wanted) {
        if (wanted == null) {
            return null;
        }
        String trimmed = wanted.trim();
        for (String theme : ClickGUIRenderHelper.THEMES) {
            if (!theme.equalsIgnoreCase(trimmed)) continue;
            return theme;
        }
        return null;
    }

    private static Setting<?> findSetting(Module module, String name) {
        if (module == null || name == null) {
            return null;
        }
        for (Setting<?> candidate : module.values) {
            if (!candidate.name.equalsIgnoreCase(name)) continue;
            return candidate;
        }
        String squeezed = name.replace(" ", "");
        for (Setting<?> candidate : module.values) {
            if (!candidate.name.replace(" ", "").equalsIgnoreCase(squeezed)) continue;
            return candidate;
        }
        return null;
    }
}

