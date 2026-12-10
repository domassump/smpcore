package com.smp.core;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.generator.ChunkGenerator;

import java.time.Duration;
import java.util.List;
import java.util.Random;

/** Lobby automático (mundo vazio com uma plataforma e painéis com os comandos). O /spawn leva pra cá. */
public final class Lobby implements Listener {
    public static final String NAME = "lobby";
    private static final String TAG = "smp_lobby";

    private final SMPPlugin pl;
    private World world;

    /** Gerador de mundo vazio. */
    private static final class VoidGen extends ChunkGenerator {
        @Override
        public Location getFixedSpawnLocation(World w, Random random) {
            return new Location(w, 0.5, 65, 0.5);
        }
    }

    public Lobby(SMPPlugin pl) {
        this.pl = pl;
    }

    public void setup() {
        try {
            WorldCreator wc = new WorldCreator(NAME);
            wc.generator(new VoidGen());
            wc.generateStructures(false);
            world = Bukkit.createWorld(wc);
        } catch (Exception e) {
            pl.getLogger().severe("Não consegui criar o mundo do lobby: " + e.getMessage());
            return;
        }
        if (world == null) return;
        world.setSpawnLocation(0, 65, 0);
        world.setDifficulty(Difficulty.PEACEFUL);
        world.setPVP(false);
        world.setTime(6000);
        world.setStorm(false);
        if (!pl.data().lobbyBuilt) {
            build();
            pl.data().lobbyBuilt = true;
            pl.data().save();
        }
        if (!pl.data().afkBuilt) {
            buildAfk();
            pl.data().afkBuilt = true;
            pl.data().save();
        }
        Bukkit.getScheduler().runTaskTimer(pl, () -> {
            if (world != null) {
                world.setTime(6000);
                world.setStorm(false);
            }
        }, 1200L, 1200L);
    }

    public World world() {
        return world;
    }

    public Location location() {
        return world == null ? null : new Location(world, 0.5, 65, 0.5, 0f, 0f);
    }

    public boolean in(World w) {
        return world != null && w != null && w.equals(world);
    }

    public void sendTo(Player p) {
        Location l = location();
        if (l == null) {
            p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&cO lobby não está disponível."));
            return;
        }
        p.teleportAsync(l);
        welcome(p);
    }

    public void welcome(Player p) {
        p.showTitle(Title.title(Txt.c(pl.getConfig().getString("lobby.titulo", "&6&lSMP")),
                Txt.c("&7Use &f/rtp &7para ir jogar!"),
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(600))));
    }

    // ------------------------------------------------------------ construção
    public void rebuild() {
        if (world == null) return;
        build();
        buildAfk();
        pl.data().lobbyBuilt = true;
        pl.data().afkBuilt = true;
        pl.data().save();
    }

    private void build() {
        for (Entity e : world.getEntities()) {
            if (e.getScoreboardTags().contains(TAG)) e.remove();
        }
        final int y = 64;
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                Material t;
                if (m == 12) t = Material.QUARTZ_BLOCK;
                else if (m == 11) t = Material.POLISHED_BLACKSTONE_BRICKS;
                else if (m <= 1) t = Material.GOLD_BLOCK;
                else if (m == 2) t = Material.QUARTZ_BLOCK;
                else t = ((x + z) & 1) == 0 ? Material.POLISHED_BLACKSTONE : Material.POLISHED_DEEPSLATE;
                set(x, y, z, t);
                for (int h = 1; h <= 8; h++) set(x, y + h, z, Material.AIR);
                if (m == 12) {
                    for (int h = 1; h <= 6; h++) set(x, y + h, z, Material.BARRIER);   // parede invisível
                }
            }
        }
        for (int cx : new int[]{-12, 12}) {
            for (int cz : new int[]{-12, 12}) {
                for (int h = 1; h <= 5; h++) set(cx, y + h, cz, Material.QUARTZ_PILLAR);
                set(cx, y + 6, cz, Material.SEA_LANTERN);
            }
        }
        for (int i = -8; i <= 8; i += 4) {      // luzes no chão
            set(i, y, -8, Material.SEA_LANTERN);
            set(i, y, 8, Material.SEA_LANTERN);
        }

        text(0.5, 71.0, -9.5, pl.getConfig().getStringList("lobby.painel-titulo"));
        text(-8.5, 68.0, -6.5, pl.getConfig().getStringList("lobby.painel-comandos"));
        text(9.5, 68.0, -6.5, pl.getConfig().getStringList("lobby.painel-dicas"));
    }

    // ------------------------------------------------------------ área AFK (x = 200)
    private static final int AFK_X = 200;

    public Location afkLocation() {
        return world == null ? null : new Location(world, AFK_X + 0.5, 65, 0.5, 0f, 0f);
    }

    public boolean inAfk(Location l) {
        return world != null && l != null && l.getWorld() != null && l.getWorld().equals(world)
                && Math.abs(l.getX() - AFK_X) <= 11 && Math.abs(l.getZ()) <= 11;
    }

    private void buildAfk() {
        for (Entity e : world.getEntities()) {
            if (e.getScoreboardTags().contains("smp_afk")) e.remove();
        }
        final int y = 64;
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                int m = Math.max(Math.abs(dx), Math.abs(dz));
                Material t;
                if (m == 10) t = Material.SEA_LANTERN;
                else if (m == 9) t = Material.DARK_PRISMARINE;
                else t = ((dx + dz) & 1) == 0 ? Material.PRISMARINE_BRICKS : Material.PRISMARINE;
                set(AFK_X + dx, y, dz, t);
                for (int h = 1; h <= 8; h++) set(AFK_X + dx, y + h, dz, Material.AIR);
                if (m == 10) {
                    for (int h = 1; h <= 6; h++) set(AFK_X + dx, y + h, dz, Material.BARRIER);
                }
            }
        }
        List<String> lines = pl.getConfig().getStringList("afk.painel");
        if (lines != null && !lines.isEmpty()) {
            Component c = Txt.c(String.join("\n", lines));
            world.spawn(new Location(world, AFK_X + 0.5, 68.0, -6.5), TextDisplay.class, td -> {
                td.text(c);
                td.setBillboard(Display.Billboard.CENTER);
                td.setAlignment(TextDisplay.TextAlignment.CENTER);
                td.setBackgroundColor(Color.fromARGB(120, 0, 0, 0));
                td.setLineWidth(400);
                td.addScoreboardTag("smp_afk");
            });
        }
    }

    private void set(int x, int y, int z, Material m) {
        Block b = world.getBlockAt(x, y, z);
        b.setType(m, false);
    }

    private void text(double x, double y, double z, List<String> lines) {
        if (lines == null || lines.isEmpty()) return;
        Component c = Txt.c(String.join("\n", lines));
        world.spawn(new Location(world, x, y, z), TextDisplay.class, td -> {
            td.text(c);
            td.setBillboard(Display.Billboard.CENTER);
            td.setAlignment(TextDisplay.TextAlignment.CENTER);
            td.setBackgroundColor(Color.fromARGB(120, 0, 0, 0));
            td.setLineWidth(400);
            td.addScoreboardTag(TAG);
        });
    }

    // ------------------------------------------------------------ proteção do lobby
    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        if (in(e.getBlock().getWorld()) && !e.getPlayer().hasPermission("smp.admin")) e.setCancelled(true);
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        if (in(e.getBlock().getWorld()) && !e.getPlayer().hasPermission("smp.admin")) e.setCancelled(true);
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player && in(e.getEntity().getWorld())) e.setCancelled(true);
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent e) {
        if (in(e.getEntity().getWorld())) e.setCancelled(true);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        if (e.getTo() == null || !in(e.getTo().getWorld())) return;
        if (e.getTo().getY() < 40) e.getPlayer().teleportAsync(location());
    }
}
