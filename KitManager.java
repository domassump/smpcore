package com.smp.core;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class KitManager {
    public record Kit(String id, String name, Material icon, long cooldownMs, boolean once, Rank rank,
                      List<String> items, List<String> missions, long money) {}

    private final Map<String, Kit> kits = new LinkedHashMap<>();

    public void load(FileConfiguration c) {
        kits.clear();
        ConfigurationSection s = c.getConfigurationSection("kits");
        if (s == null) return;
        for (String id : s.getKeys(false)) {
            ConfigurationSection k = s.getConfigurationSection(id);
            if (k == null) continue;
            Material icon = Material.matchMaterial(k.getString("icone", "CHEST"));
            if (icon == null) icon = Material.CHEST;
            Rank r = Rank.parse(k.getString("rank", "NORMAL"));
            kits.put(id.toLowerCase(), new Kit(id.toLowerCase(), k.getString("nome", id), icon,
                    (long) (k.getDouble("recarga-horas", 24) * 3600_000L), k.getBoolean("unico", false),
                    r == null ? Rank.NORMAL : r, k.getStringList("itens"), k.getStringList("missoes"),
                    k.getLong("dinheiro", 0)));
        }
    }

    public Map<String, Kit> all() {
        return kits;
    }

    public Kit get(String id) {
        return kits.get(id.toLowerCase());
    }

    /** Tenta resgatar. Retorna mensagem de erro, ou null se deu certo. */
    public String claim(Player p, PlayerData d, Kit k) {
        if (d.rank.ordinal() < k.rank().ordinal()) return "&cEsse kit é para o rank " + k.rank().colored() + "&c ou superior.";
        Missions ms = SMPPlugin.get().missions();
        for (String mid : k.missions()) {
            Missions.Def m = ms.get(mid);
            if (m != null && !ms.done(d, m)) return "&cFalta completar a missão: &f" + m.name();
        }
        long now = System.currentTimeMillis();
        long next = d.kitNext.getOrDefault(k.id(), 0L);
        if (now < next) {
            if (next == Long.MAX_VALUE) return "&cVocê já resgatou esse kit (é único).";
            return "&cEsse kit estará disponível em &f" + Money.time((next - now) / 1000);
        }
        for (String spec : k.items()) {
            ItemStack it = Items.parse(spec);
            if (it != null) Items.give(p, it);
        }
        if (k.money() > 0) d.money += k.money();
        d.kitNext.put(k.id(), k.once() ? Long.MAX_VALUE : now + k.cooldownMs());
        if (!k.once()) {                         // kit diário: refaça as missões para pegar de novo
            for (String mid : k.missions()) {
                Missions.Def m = ms.get(mid);
                if (m != null) d.missionBase.put(mid, ms.raw(d, m));
            }
        }
        return null;
    }

    /** Texto curto do status para o menu. */
    public String status(PlayerData d, Kit k) {
        if (d.rank.ordinal() < k.rank().ordinal()) return "&cBloqueado (rank " + k.rank().label + ")";
        Missions ms = SMPPlugin.get().missions();
        for (String mid : k.missions()) {
            Missions.Def m = ms.get(mid);
            if (m != null && !ms.done(d, m)) return "&cMissões incompletas";
        }
        long next = d.kitNext.getOrDefault(k.id(), 0L);
        long now = System.currentTimeMillis();
        if (now < next) return next == Long.MAX_VALUE ? "&7Já resgatado" : "&eRecarga: " + Money.time((next - now) / 1000);
        return "&aDisponível! Clique para resgatar";
    }
}
