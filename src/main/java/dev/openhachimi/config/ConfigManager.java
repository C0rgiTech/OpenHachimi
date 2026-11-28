/*
 * Decompiled with CFR.
 */
package dev.openhachimi.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.security.NativeStringUtil;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.EnumSetting;
import dev.openhachimi.settings.IntSetting;
import dev.openhachimi.settings.ListSetting;
import dev.openhachimi.settings.ModeSetting;
import dev.openhachimi.settings.NumberSetting;
import dev.openhachimi.settings.Setting;
import dev.openhachimi.utils.EventDispatcherImpl;
import java.io.File;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;

public class ConfigManager {
    public static final String DIR_NAME = null;
    public static final String CONFIG_DIR_NAME = null;
    public static final String EXTENSION = null;
    private final String name;
    private final File file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private static final String CRYPT_KEY = null;

    public String getName() {
        return this.name;
    }

    public ConfigManager(String name) {
        this.name = name;
        this.file = ConfigManager.fileFor(name);
        File parent = this.file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
    }

    public void load() {
        if (!this.file.exists()) {
            this.save();
            return;
        }
        try {
            String encryptedContent = Files.readString(this.file.toPath()).trim();
            if (encryptedContent.isEmpty()) {
                return;
            }
            String decryptedJson = NativeStringUtil.decryptFromBase64(encryptedContent, "LaXmg9Smo!PQsb!roPbz@OmsAhczxaAdobeEbnmAZfg+@=Hx!");
            JsonObject jsonObject = (JsonObject)this.gson.fromJson(decryptedJson, JsonObject.class);
            if (jsonObject == null || !jsonObject.has("Modules")) {
                return;
            }
            JsonObject modulesObject = jsonObject.getAsJsonObject("Modules");
            for (Module m : ModuleManager.modules) {
                boolean state;
                String moduleKey = m.name;
                if (!modulesObject.has(moduleKey) && "AntiNick".equals(moduleKey) && modulesObject.has("NickDetector")) {
                    moduleKey = "NickDetector";
                }
                if (!modulesObject.has(moduleKey)) continue;
                JsonObject moduleObject = modulesObject.getAsJsonObject(moduleKey);
                if (moduleObject.has("State") && m.enabled != (state = moduleObject.get("State").getAsBoolean())) {
                    m.toggle();
                }
                if (moduleObject.has("Key")) {
                    m.key = moduleObject.get("Key").getAsInt();
                }
                if (!moduleObject.has("Values")) continue;
                JsonObject valueObject = moduleObject.getAsJsonObject("Values");
                m.prepareSettings(valueObject);
                for (Setting<?> v : m.values) {
                    if (!valueObject.has(v.name)) continue;
                    try {
                        if (v instanceof BooleanSetting) {
                            BooleanSetting bv = (BooleanSetting)v;
                            bv.set(valueObject.get(v.name).getAsBoolean());
                            continue;
                        }
                        if (v instanceof ModeSetting) {
                            ModeSetting mv = (ModeSetting)v;
                            mv.set(valueObject.get(v.name).getAsString());
                            continue;
                        }
                        if (v instanceof IntSetting) {
                            IntSetting sv = (IntSetting)v;
                            sv.set(valueObject.get(v.name).getAsString());
                            continue;
                        }
                        if (v instanceof EnumSetting) {
                            EnumSetting kv = (EnumSetting)v;
                            kv.setUnchecked(valueObject.get(v.name).getAsInt());
                            continue;
                        }
                        if (v instanceof ListSetting) {
                            ListSetting nv = (ListSetting)v;
                            nv.setUnchecked(valueObject.get(v.name).getAsInt());
                            continue;
                        }
                        if (!(v instanceof NumberSetting)) continue;
                        NumberSetting fv = (NumberSetting)v;
                        fv.setUnchecked(Float.valueOf(valueObject.get(v.name).getAsFloat()));
                    }
                    catch (Exception exception) {}
                }
            }
        }
        catch (Exception e) {
            EventDispatcherImpl.log("Failed to load config: " + this.name + " - " + e.getMessage());
        }
    }

    public void save() {
        block22: {
            try {
                JsonObject jsonObject = new JsonObject();
                jsonObject.addProperty("Time", (Number)System.currentTimeMillis());
                JsonObject modulesObject = new JsonObject();
                for (Module m : ModuleManager.modules) {
                    JsonObject moduleObject = new JsonObject();
                    moduleObject.addProperty("State", Boolean.valueOf(m.enabled));
                    moduleObject.addProperty("Key", (Number)m.key);
                    JsonObject valueObject = new JsonObject();
                    for (Setting<?> v : m.values) {
                        if (v instanceof BooleanSetting) {
                            valueObject.addProperty(v.name, (Boolean)v.get());
                            continue;
                        }
                        if (v instanceof ModeSetting) {
                            valueObject.addProperty(v.name, (String)v.get());
                            continue;
                        }
                        if (v instanceof IntSetting) {
                            valueObject.addProperty(v.name, (String)v.get());
                            continue;
                        }
                        if (v instanceof EnumSetting) {
                            valueObject.addProperty(v.name, (Number)((Integer)v.get()));
                            continue;
                        }
                        if (v instanceof ListSetting) {
                            valueObject.addProperty(v.name, (Number)((Integer)v.get()));
                            continue;
                        }
                        if (!(v instanceof NumberSetting)) continue;
                        valueObject.addProperty(v.name, (Number)((Float)v.get()));
                    }
                    moduleObject.add("Values", (JsonElement)valueObject);
                    modulesObject.add(m.name, (JsonElement)moduleObject);
                }
                jsonObject.add("Modules", (JsonElement)modulesObject);
                String jsonStr = this.gson.toJson((JsonElement)jsonObject);
                String sealed = NativeStringUtil.encryptToBase64(jsonStr, "LaXmg9Smo!PQsb!roPbz@OmsAhczxaAdobeEbnmAZfg+@=Hx!");
                if (sealed == null || sealed.isEmpty()) {
                    return;
                }
                File parent = this.file.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
                }
                File tmp = new File(parent, this.file.getName() + ".tmp");
                try (PrintWriter writer = new PrintWriter(tmp);){
                    writer.println(sealed);
                }
                if (tmp.renameTo(this.file)) break block22;
                try (PrintWriter writer = new PrintWriter(this.file)) {
                    writer.println(sealed);
                }
                tmp.delete();
            }
            catch (Exception e) {
                EventDispatcherImpl.log("Failed to save config: " + this.name + " - " + e.getMessage());
            }
        }
    }

    public File getFile() {
        return this.file;
    }

    public boolean exists() {
        return this.file.exists();
    }

    public static boolean isValidName(String name) {
        if (name == null) {
            return false;
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.length() > 32) {
            return false;
        }
        if (trimmed.startsWith(".") || trimmed.contains("..")) {
            return false;
        }
        for (char c : "\\/:*?\"<>|".toCharArray()) {
            if (trimmed.indexOf(c) < 0) continue;
            return false;
        }
        for (int i = 0; i < trimmed.length(); ++i) {
            if (!Character.isWhitespace(trimmed.charAt(i))) continue;
            return false;
        }
        return true;
    }

    public static List<String> listNames() {
        ArrayList<String> names = new ArrayList<String>();
        File[] files = ConfigManager.resolveConfigDir().listFiles();
        if (files == null) {
            return names;
        }
        for (File candidate : files) {
            String fileName;
            if (!candidate.isFile() || !(fileName = candidate.getName()).toLowerCase(Locale.ROOT).endsWith(".bin")) continue;
            names.add(fileName.substring(0, fileName.length() - ".bin".length()));
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public static File fileFor(String name) {
        return new File(ConfigManager.resolveConfigDir(), name + ".bin");
    }

    public static File resolveConfigDir() {
        File adamDir = new File(Minecraft.getInstance().gameDirectory, "heypixel");
        return new File(adamDir, "config");
    }
}

