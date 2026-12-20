package com.dexter.client.module;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Base class of every feature (named Mod to avoid java.lang.Module clashes). */
public abstract class Mod {
    protected final MinecraftClient mc = MinecraftClient.getInstance();

    private final String name;
    private final Category category;
    private final int key;
    private boolean enabled;
    private final List<Setting> settings = new ArrayList<>();

    protected Mod(String name, Category category, int key) {
        this.name = name;
        this.category = category;
        this.key = key;
    }

    protected Setting add(Setting s) {
        settings.add(s);
        return s;
    }

    public String name() { return name; }
    public Category category() { return category; }
    public int key() { return key; }
    public boolean isEnabled() { return enabled; }
    public List<Setting> settings() { return Collections.unmodifiableList(settings); }

    public boolean on(String settingName) {
        for (Setting s : settings) if (s.name().equals(settingName)) return s.enabled();
        return false;
    }

    public void toggle() { setEnabled(!enabled); }

    public void setEnabled(boolean value) {
        if (value == enabled) return;
        enabled = value;
        if (value) onEnable(); else onDisable();
    }

    public void onTick() {}
    protected void onEnable() {}
    protected void onDisable() {}
}
