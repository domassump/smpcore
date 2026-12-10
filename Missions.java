package com.smp.core;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class Missions {
    public record Def(String id, String name, String type, Set<String> targets, long amount) {}

    private final Map<String, Def> defs = new LinkedHashMap<>();

    public void load(FileConfiguration c) {
        defs.clear();
        ConfigurationSection s = c.getConfigurationSection("missoes");
        if (s == null) return;
        for (String id : s.getKeys(false)) {
            ConfigurationSection m = s.getConfigurationSection(id);
            if (m == null) continue;
            Set<String> targets = new HashSet<>();
            for (String t : m.getStringList("alvos")) targets.add(t.toUpperCase(Locale.ROOT));
            defs.put(id, new Def(id, m.getString("nome", id), m.getString("tipo", "BREAK").toUpperCase(Locale.ROOT),
                    targets, m.getLong("quantidade", 1)));
        }
    }

    public Def get(String id) {
        return defs.get(id);
    }

    public long raw(PlayerData d, Def m) {
        return switch (m.type()) {
            case "PLAYTIME" -> d.playSeconds / 60;
            case "SELL" -> d.sellEarned;
            default -> d.missions.getOrDefault(m.id(), 0L);
        };
    }

    public long progress(PlayerData d, Def m) {
        long v = raw(d, m) - d.missionBase.getOrDefault(m.id(), 0L);
        return Math.max(0, Math.min(v, m.amount()));
    }

    public boolean done(PlayerData d, Def m) {
        return progress(d, m) >= m.amount();
    }

    /** Soma progresso das missões BREAK/KILL que combinam com o alvo. */
    public void add(PlayerData d, String type, String key, long n) {
        for (Def m : defs.values()) {
            if (!m.type().equals(type)) continue;
            if (!m.targets().isEmpty() && !m.targets().contains(key)) continue;
            d.missions.merge(m.id(), n, Long::sum);
        }
    }
}
