package com.smp.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** /afk: área segura onde se ganha pontos (1 por minuto). 100 pontos = 1 spawner à escolha. */
public final class Afk {
    private final SMPPlugin pl;
    private final Map<UUID, Location> back = new HashMap<>();
    private final Map<UUID, Integer> secs = new HashMap<>();

    public Afk(SMPPlugin pl) {
        this.pl = pl;
    }

    private void msg(Player p, String t) {
        p.sendMessage(Txt.c(SMPPlugin.PREFIX + t));
    }

    public boolean inArea(Player p) {
        return pl.lobby().inAfk(p.getLocation());
    }

    public static EntityType type(String name) {
        if (name == null) return null;
        return Registry.ENTITY_TYPE.get(NamespacedKey.minecraft(name.toLowerCase(Locale.ROOT).trim()));
    }

    public void toggle(Player p) {
        if (inArea(p)) {
            leave(p);
            return;
        }
        Location dest = pl.lobby().afkLocation();
        if (dest == null) {
            msg(p, "&cA área AFK não está disponível.");
            return;
        }
        back.put(p.getUniqueId(), p.getLocation());
        secs.put(p.getUniqueId(), 0);
        p.teleportAsync(dest);
        int per = pl.getConfig().getInt("afk.pontos-por-minuto", 1);
        msg(p, "&aVocê está na área AFK. Ganha &f" + per + " ponto(s) por minuto &7(ninguém ataca ninguém aqui).");
        msg(p, "&7Troque pontos por spawners com &f/afk loja&7. Para sair, digite &f/afk &7de novo.");
    }

    public void leave(Player p) {
        Location b = back.remove(p.getUniqueId());
        secs.remove(p.getUniqueId());
        if (b == null || b.getWorld() == null || pl.lobby().inAfk(b)) b = pl.lobby().location();
        if (b == null) b = Bukkit.getWorlds().get(0).getSpawnLocation();
        p.teleportAsync(b);
        msg(p, "&7Você saiu da área AFK.");
    }

    /** Chamado a cada segundo. */
    public void tick() {
        int per = pl.getConfig().getInt("afk.pontos-por-minuto", 1);
        int cost = pl.getConfig().getInt("afk.custo-spawner", 100);
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            if (!inArea(p)) {
                secs.remove(id);
                continue;
            }
            PlayerData d = pl.data().get(p);
            int s = secs.merge(id, 1, Integer::sum);
            if (s >= 60) {
                secs.put(id, 0);
                boolean had = d.afkPoints >= cost;
                d.afkPoints += per;
                p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.4f);
                p.sendActionBar(Txt.c("&a+" + per + " ponto AFK! &7Total: &b" + d.afkPoints));
                if (!had && d.afkPoints >= cost) msg(p, "&aVocê já tem &b" + d.afkPoints + " pontos&a! Use &f/afk loja &apara pegar um spawner.");
            } else {
                p.sendActionBar(Txt.c("&bAFK &7| pontos: &f" + d.afkPoints + " &7| próximo ponto em &f" + (60 - s) + "s"));
            }
        }
    }

    public ItemStack spawnerItem(EntityType t) {
        ItemStack it = new ItemStack(Material.SPAWNER);
        if (it.getItemMeta() instanceof BlockStateMeta bsm && bsm.getBlockState() instanceof CreatureSpawner cs) {
            cs.setSpawnedType(t);
            bsm.setBlockState(cs);
            bsm.displayName(Txt.item("&6Spawner de " + Menus.pretty(t.getKey().getKey())));
            bsm.lore(List.of(Txt.item("&7Ganho na área &f/afk")));
            it.setItemMeta(bsm);
        }
        return it;
    }

    public void exchange(Player p, EntityType t) {
        if (pl.combat().blocked(p)) return;
        PlayerData d = pl.data().get(p);
        int cost = pl.getConfig().getInt("afk.custo-spawner", 100);
        if (d.afkPoints < cost) {
            msg(p, "&cVocê precisa de &f" + cost + " pontos &c(tem " + d.afkPoints + ").");
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        d.afkPoints -= cost;
        Items.give(p, spawnerItem(t));
        msg(p, "&aVocê trocou &f" + cost + " pontos &apor um &6Spawner de " + Menus.pretty(t.getKey().getKey()) + "&a!");
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
    }
}
