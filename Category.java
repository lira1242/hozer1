package com.dexter.client.module;

public enum Category {
    COMBAT("Combat"), MOVEMENT("Movement"), VISUALS("Visuals"), PLAYER("Player"), OTHER("Other");

    private final String title;

    Category(String title) { this.title = title; }

    public String title() { return title; }
}
