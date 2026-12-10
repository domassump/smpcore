package com.smp.core;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Tempo de combate: depois de brigar com outro jogador, não dá para usar /shop, /rtp, /home, /spawn... */
public final class Combat implements Listener {
    private final SMPPlugin pl;
    private final Map<UUID, Long> until = new HashMap<>();

    public Combat(SMPPlugin pl) {
        this.pl = pl;
    }

    private long seconds() {
        return pl.getConfig().getLong("combate.segundos", 30);
    }

    public long remaining(Player p) {
        Long u = until.get(p.getUniqueId());
        if (u == null) return 0;
        return Math.max(0, (u - System.currentTimeMillis() + 999) / 1000);
    }

    public boolean inCombat(Player p) {
        return remaining(p) > 0;
    }

    /** Se estiver em combate, avisa e retorna true. */
    public boolean blocked(Player p) {
        long r = remaining(p);
        if (r <= 0) return false;
        p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&cVocê está em combate! Aguarde &f" + r + "s &cpara usar isso."));
        return true;
    }

    private void tag(Player p) {
        boolean was = inCombat(p);
        until.put(p.getUniqueId(), System.currentTimeMillis() + seconds() * 1000L);
        if (!was) p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&cVocê entrou em combate! Não saia por &f" + seconds() + "s&c. Loja, teleportes e kits ficam bloqueados."));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        Entity d = e.getDamager();
        Player attacker = null;
        if (d instanceof Player pd) attacker = pd;
        else if (d instanceof Projectile pr && pr.getShooter() instanceof Player ps) attacker = ps;
        if (attacker == null || attacker.equals(victim)) return;
        tag(victim);
        tag(attacker);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        until.remove(e.getEntity().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        until.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        if (!inCombat(p)) return;
        String msg = e.getMessage();
        if (msg.length() < 2) return;
        String label = msg.substring(1).split(" ")[0].toLowerCase(Locale.ROOT);
        Command c = Bukkit.getCommandMap().getCommand(label);
        String name = c != null ? c.getName().toLowerCase(Locale.ROOT) : label;
        Set<String> blocked = new HashSet<>();
        for (String b : pl.getConfig().getStringList("combate.comandos-bloqueados")) blocked.add(b.toLowerCase(Locale.ROOT));
        if (blocked.contains(name) || blocked.contains(label)) {
            e.setCancelled(true);
            blocked(p);
        }
    }

    /** A cada segundo: mostra o tempo na barra de ação e libera quando acaba. */
    public void tick() {
        Iterator<Map.Entry<UUID, Long>> it = until.entrySet().iterator();
        long now = System.currentTimeMillis();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> en = it.next();
            Player p = Bukkit.getPlayer(en.getKey());
            if (p == null) {
                it.remove();
                continue;
            }
            if (now >= en.getValue()) {
                it.remove();
                p.sendActionBar(Txt.c("&aVocê saiu de combate."));
                p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&aVocê saiu de combate. Já pode usar os comandos de novo."));
            } else {
                p.sendActionBar(Txt.c("&cEm combate: &f" + ((en.getValue() - now + 999) / 1000) + "s"));
            }
        }
    }
}
