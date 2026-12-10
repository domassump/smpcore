package com.smp.core;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DataStore {
    private final SMPPlugin plugin;
    private final File file;
    private final Map<UUID, PlayerData> map = new ConcurrentHashMap<>();
    /** Local do /spawn (world;x;y;z;yaw;pitch) ou null = spawn do mundo. */
    public String spawn;
    /** O lobby já foi construído? */
    public boolean lobbyBuilt;
    public boolean afkBuilt;

    public DataStore(SMPPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "dados.yml");
    }

    public void load() {
        map.clear();
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        spawn = y.getString("spawn");
        lobbyBuilt = y.getBoolean("lobbyBuilt", false);
        afkBuilt = y.getBoolean("afkBuilt", false);
        ConfigurationSection players = y.getConfigurationSection("players");
        if (players == null) return;
        for (String key : players.getKeys(false)) {
            ConfigurationSection s = players.getConfigurationSection(key);
            if (s == null) continue;
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            PlayerData d = new PlayerData(id, s.getString("name", "?"));
            d.money = s.getLong("money", 0);
            Rank r = Rank.parse(s.getString("rank", "NORMAL"));
            d.rank = r == null ? Rank.NORMAL : r;
            d.playSeconds = s.getLong("playSeconds", 0);
            d.sellEarned = s.getLong("sellEarned", 0);
            d.afkPoints = s.getLong("afkPoints", 0);
            d.rankExpires = s.getLong("rankExpires", 0);
            ConfigurationSection h = s.getConfigurationSection("homes");
            if (h != null) for (String k : h.getKeys(false)) d.homes.put(k, h.getString(k, ""));
            ConfigurationSection m = s.getConfigurationSection("missions");
            if (m != null) for (String k : m.getKeys(false)) d.missions.put(k, m.getLong(k));
            ConfigurationSection mb = s.getConfigurationSection("missionBase");
            if (mb != null) for (String k : mb.getKeys(false)) d.missionBase.put(k, mb.getLong(k));
            ConfigurationSection kn = s.getConfigurationSection("kitNext");
            if (kn != null) for (String k : kn.getKeys(false)) d.kitNext.put(k, kn.getLong(k));
            map.put(id, d);
        }
    }

    public synchronized void save() {
        YamlConfiguration y = new YamlConfiguration();
        if (spawn != null) y.set("spawn", spawn);
        y.set("lobbyBuilt", lobbyBuilt);
        y.set("afkBuilt", afkBuilt);
        for (PlayerData d : map.values()) {
            String p = "players." + d.id + ".";
            y.set(p + "name", d.name);
            y.set(p + "money", d.money);
            y.set(p + "rank", d.rank.name());
            y.set(p + "playSeconds", d.playSeconds);
            y.set(p + "sellEarned", d.sellEarned);
            y.set(p + "afkPoints", d.afkPoints);
            y.set(p + "rankExpires", d.rankExpires);
            for (Map.Entry<String, Long> e : d.missionBase.entrySet()) y.set(p + "missionBase." + e.getKey(), e.getValue());
            for (Map.Entry<String, String> e : d.homes.entrySet()) y.set(p + "homes." + e.getKey(), e.getValue());
            for (Map.Entry<String, Long> e : d.missions.entrySet()) y.set(p + "missions." + e.getKey(), e.getValue());
            for (Map.Entry<String, Long> e : d.kitNext.entrySet()) y.set(p + "kitNext." + e.getKey(), e.getValue());
        }
        try {
            plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Erro ao salvar dados.yml: " + e.getMessage());
        }
    }

    /** Pega (ou cria) os dados de um jogador online. */
    public PlayerData get(Player p) {
        PlayerData d = map.get(p.getUniqueId());
        if (d == null) {
            d = new PlayerData(p.getUniqueId(), p.getName());
            d.money = plugin.getConfig().getLong("dinheiro-inicial", 5000);
            map.put(p.getUniqueId(), d);
        }
        d.name = p.getName();
        return d;
    }

    public java.util.Collection<PlayerData> all() {
        return map.values();
    }

    public PlayerData peek(UUID id) {
        return map.get(id);
    }

    public PlayerData byName(String name) {
        for (PlayerData d : map.values()) if (d.name.equalsIgnoreCase(name)) return d;
        return null;
    }
}
