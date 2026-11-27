/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import com.google.gson.JsonObject;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.settings.DoubleSetting;
import dev.openhachimi.settings.IntSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.entity.Entity;

public class FriendModule
extends Module {
    public static FriendModule instance;
    private static final int MAX_FRIENDS = 64;
    private final List<IntSetting> rows = new ArrayList<IntSetting>();
    private final DoubleSetting add;
    private final DoubleSetting remove;

    public FriendModule() {
        super("Friend", Category.MISC);
        instance = this;
        this.add = new DoubleSetting("Add Friend", "+ Add Friend", new Runnable(){

            @Override
            public void run() {
                FriendModule.this.appendRow();
            }
        });
        this.remove = new DoubleSetting("Remove Friend", "- Remove Friend", new Runnable(){

            @Override
            public void run() {
                FriendModule.this.dropRow();
            }
        });
        this.appendRow();
    }

    private List<String> names() {
        ArrayList<String> out = new ArrayList<String>();
        for (IntSetting row : this.rows) {
            String name = FriendModule.normalize((String)row.get());
            if (name.isEmpty() || out.contains(name)) continue;
            out.add(name);
        }
        return out;
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean addName(String value) {
        FriendModule self = instance;
        if (self == null) {
            return false;
        }
        String name = FriendModule.normalize(value);
        if (name.isEmpty()) {
            return false;
        }
        for (IntSetting row : self.rows) {
            if (!FriendModule.normalize((String)row.get()).equals(name)) continue;
            return false;
        }
        for (IntSetting row : self.rows) {
            if (!FriendModule.normalize((String)row.get()).isEmpty()) continue;
            row.set(name);
            return true;
        }
        if (self.rows.size() >= 64) {
            return false;
        }
        self.appendRow();
        self.rows.get(self.rows.size() - 1).set(name);
        return true;
    }

    public static boolean isFriend(Entity entity) {
        if (entity == null) {
            return false;
        }
        return FriendModule.isFriendName(entity.getName().getString());
    }

    private void appendRow() {
        if (this.rows.size() >= 64) {
            return;
        }
        this.rows.add(new IntSetting("Friend " + (this.rows.size() + 1), "", 16));
        this.rebuild();
    }

    private void dropRow() {
        if (this.rows.size() <= 1) {
            this.rows.get(0).set("");
            this.rebuild();
            return;
        }
        this.rows.remove(this.rows.size() - 1);
        this.rebuild();
    }

    public static boolean removeName(String value) {
        FriendModule self = instance;
        if (self == null) {
            return false;
        }
        String name = FriendModule.normalize(value);
        if (name.isEmpty()) {
            return false;
        }
        for (IntSetting row : self.rows) {
            if (!FriendModule.normalize((String)row.get()).equals(name)) continue;
            row.set("");
            return true;
        }
        return false;
    }

    private void rebuild() {
        this.values.clear();
        for (IntSetting row : this.rows) {
            this.values.add(row);
        }
        this.values.add(this.add);
        this.values.add(this.remove);
        this.values.add(this.invisible);
    }

    public static String namesJoined() {
        FriendModule self = instance;
        if (self == null) {
            return "";
        }
        return String.join((CharSequence)", ", self.names());
    }

    @Override
    public void prepareSettings(JsonObject values) {
        int count = 1;
        if (values != null) {
            for (int i = 1; i <= 64; ++i) {
                if (!values.has("Friend " + i)) continue;
                count = i;
            }
        }
        while (this.rows.size() < count) {
            this.rows.add(new IntSetting("Friend " + (this.rows.size() + 1), "", 16));
        }
        while (this.rows.size() > count) {
            this.rows.remove(this.rows.size() - 1);
        }
        this.rebuild();
    }

    public static boolean isFriendName(String value) {
        FriendModule self = instance;
        if (self == null || !self.enabled) {
            return false;
        }
        String target = FriendModule.normalize(value);
        if (target.isEmpty()) {
            return false;
        }
        for (String name : self.names()) {
            if (!name.equals(target)) continue;
            return true;
        }
        return false;
    }
}

