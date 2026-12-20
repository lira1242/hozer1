package com.dexter.client.module;

public final class Setting {
    private final String name;
    private final boolean bool;
    private final double min;
    private final double max;
    private double value;

    private Setting(String name, boolean bool, double value, double min, double max) {
        this.name = name;
        this.bool = bool;
        this.value = value;
        this.min = min;
        this.max = max;
    }

    public static Setting num(String name, double def, double min, double max) {
        return new Setting(name, false, def, min, max);
    }

    public static Setting bool(String name, boolean def) {
        return new Setting(name, true, def ? 1 : 0, 0, 1);
    }

    public String name() { return name; }
    public boolean isBool() { return bool; }
    public double min() { return min; }
    public double max() { return max; }
    public double number() { return value; }
    public int integer() { return (int) Math.round(value); }
    public boolean enabled() { return value >= 0.5; }

    public void set(double v) { this.value = Math.max(min, Math.min(max, v)); }
    public void flip() { this.value = enabled() ? 0 : 1; }
}
