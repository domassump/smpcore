package com.smp.core;

public enum Rank {
    NORMAL("Normal", "&7"),
    VIP("VIP", "&a"),
    PLUS("PLUS", "&b"),
    ELITE("ELITE", "&6"),
    DONO("DONO", "&c&l");

    public final String label;
    public final String color;

    Rank(String label, String color) {
        this.label = label;
        this.color = color;
    }

    /** Ex.: "&a[VIP] " (vazio para NORMAL) */
    public String tag() {
        return this == NORMAL ? "" : color + "[" + label + "] ";
    }

    public String colored() {
        return color + label;
    }

    public int homes() {
        return SMPPlugin.get().getConfig().getInt("ranks." + name().toLowerCase() + ".homes", 2);
    }

    /** Bônus de venda em % */
    public double sellBonus() {
        return SMPPlugin.get().getConfig().getDouble("ranks." + name().toLowerCase() + ".bonus-venda", 0);
    }

    public static Rank parse(String s) {
        if (s == null) return null;
        for (Rank r : values()) if (r.name().equalsIgnoreCase(s)) return r;
        return null;
    }
}
