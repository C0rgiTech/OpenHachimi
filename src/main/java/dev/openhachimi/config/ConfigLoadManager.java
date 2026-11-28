/*
 * Decompiled with CFR.
 */
package dev.openhachimi.config;

import dev.openhachimi.config.ConfigManager;

public class ConfigLoadManager {
    public static final String DEFAULT_PROFILE = null;
    private static ConfigLoadManager instance;
    private String currentConfig = "default";

    public ConfigLoadManager() {
        new ConfigManager(this.currentConfig).load();
    }

    public static ConfigLoadManager getInstance() {
        if (instance == null) {
            ConfigLoadManager.init();
        }
        return instance;
    }

    public static void init() {
        if (instance == null) {
            instance = new ConfigLoadManager();
        }
    }

    public void loadConfig(String name) {
        this.currentConfig = name;
        new ConfigManager(this.currentConfig).load();
    }

    public void loadConfig() {
        new ConfigManager(this.currentConfig).load();
    }

    public void saveConfig(String name) {
        this.currentConfig = name;
        new ConfigManager(this.currentConfig).save();
    }

    public void saveConfig() {
        new ConfigManager(this.currentConfig).save();
    }

    public String getCurrentConfig() {
        return this.currentConfig;
    }
}

