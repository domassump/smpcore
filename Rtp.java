package com.smp.core;

import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Teleporte aleatório: mundo normal, nether ou end (o jogador escolhe). */
public final class Rtp {
    private static final Set<Material> BAD = EnumSet.of(Material.MAGMA_BLOCK, Material.CACTUS, Material.CAMPFIRE,
            Material.SOUL_CAMPFIRE, Material.FIRE, Material.SOUL_FIRE, Material.POWDER_SNOW, Material.BEDROCK,
            Material.SWEET_BERRY_BUSH, Material.WITHER_ROSE, Material.COBWEB);

    private final SMPPlugin pl;
    private final Random rnd = new Random();
    private final Map<UUID, Long> cooldown = new HashMap<>();

    public Rtp(SMPPlugin pl) {
        this.pl = pl;
    }

    private void msg(Player p, String t) {
        p.sendMessage(Txt.c(SMPPlugin.PREFIX + t));
    }

    /** key = overworld | nether | end */
    public World world(String key) {
        String name = pl.getConfig().getString("rtp.mundos." + key, "");
        World w = name.isEmpty() ? null : Bukkit.getWorld(name);
        if (w != null) return w;
        World.Environment env = key.equals("nether") ? World.Environment.NETHER
                : key.equals("end") ? World.Environment.THE_END : World.Environment.NORMAL;
        for (World x : Bukkit.getWorlds()) {
            if (x.getName().equalsIgnoreCase(Lobby.NAME)) continue;
            if (x.getEnvironment() == env) return x;
        }
        return null;
    }

    public void go(Player p, String key) {
        if (pl.combat().blocked(p)) return;
        long now = System.currentTimeMillis();
        long wait = pl.getConfig().getLong("rtp.espera-segundos", 30) * 1000L;
        Long last = cooldown.get(p.getUniqueId());
        if (last != null && now - last < wait && !p.hasPermission("smp.admin")) {
            msg(p, "&cAguarde &f" + ((wait - (now - last)) / 1000 + 1) + "s &cpara usar o /rtp de novo.");
            return;
        }
        World w = world(key);
        if (w == null) {
            msg(p, "&cEsse mundo não existe no servidor.");
            return;
        }
        cooldown.put(p.getUniqueId(), now);
        msg(p, "&7Procurando um lugar seguro...");
        attempt(p, w, key, 0);
    }

    private void attempt(Player p, World w, String key, int n) {
        int max = pl.getConfig().getInt("rtp.tentativas", 60);
        if (n >= max) {
            cooldown.remove(p.getUniqueId());
            msg(p, "&cNão achei um lugar seguro agora. Tente de novo!");
            return;
        }
        int rmin = pl.getConfig().getInt("rtp.raio." + key + ".min", 500);
        int rmax = pl.getConfig().getInt("rtp.raio." + key + ".max", 5000);
        double ang = rnd.nextDouble() * Math.PI * 2;
        double r = rmin + rnd.nextDouble() * Math.max(1, rmax - rmin);
        final int x = (int) (Math.cos(ang) * r);
        final int z = (int) (Math.sin(ang) * r);
        w.getChunkAtAsync(x >> 4, z >> 4).thenAccept(chunk -> Bukkit.getScheduler().runTask(pl, () -> {
            if (!p.isOnline()) return;
            Location loc = safe(w, x, z);
            if (loc == null) {
                attempt(p, w, key, n + 1);
                return;
            }
            p.teleportAsync(loc);
            msg(p, "&aTeleportado! Coordenadas: &f" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ());
        }));
    }

    private boolean ground(Block b) {
        Material t = b.getType();
        return t.isSolid() && !b.isLiquid() && !BAD.contains(t);
    }

    private boolean free(Block b) {
        return b.isPassable() && !b.isLiquid() && !BAD.contains(b.getType());
    }

    private Location safe(World w, int x, int z) {
        int y = -1;
        if (w.getEnvironment() == World.Environment.NETHER) {
            for (int yy = 120; yy > 32; yy--) {
                Block b = w.getBlockAt(x, yy, z);
                if (ground(b) && free(w.getBlockAt(x, yy + 1, z)) && free(w.getBlockAt(x, yy + 2, z))) {
                    y = yy + 1;
                    break;
                }
            }
            if (y < 0) return null;
        } else {
            int top = w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
            Block b = w.getBlockAt(x, top, z);
            if (!ground(b)) return null;
            if (!free(w.getBlockAt(x, top + 1, z)) || !free(w.getBlockAt(x, top + 2, z))) return null;
            y = top + 1;
        }
        return new Location(w, x + 0.5, y, z + 0.5, rnd.nextFloat() * 360f - 180f, 0f);
    }
}
