package com.smp.core;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class GameListener implements Listener {
    private final SMPPlugin pl;

    public GameListener(SMPPlugin pl) {
        this.pl = pl;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        PlayerData d = pl.data().get(p);
        pl.board().join(p);
        pl.ah().deliverPending(p);
        pl.vip().tick();
        String mode = pl.getConfig().getString("lobby.ao-entrar", "primeira-vez");
        boolean go = mode.equalsIgnoreCase("sempre") || (mode.equalsIgnoreCase("primeira-vez") && !p.hasPlayedBefore());
        if (go) org.bukkit.Bukkit.getScheduler().runTaskLater(pl, () -> pl.lobby().sendTo(p), 10L);
        p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&7Bem-vindo! Use &f/spawn&7, &f/rtp&7, &f/shop&7, &f/pvp&7, &f/ah&7, &f/kit&7. Você tem &a" + Money.full(d.money)));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        pl.board().quit(e.getPlayer());
    }

    @EventHandler
    public void onChat(AsyncChatEvent e) {
        PlayerData d = pl.data().peek(e.getPlayer().getUniqueId());
        final String tag = d == null ? "" : d.rank.tag();
        e.renderer(ChatRenderer.viewerUnaware((source, name, message) ->
                Txt.c(tag + "&f").append(name).append(Txt.c(" &8» &f")).append(message)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        pl.missions().add(pl.data().get(p), "BREAK", e.getBlock().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onKill(EntityDeathEvent e) {
        Player killer = e.getEntity().getKiller();
        if (killer == null) return;
        pl.missions().add(pl.data().get(killer), "KILL", e.getEntityType().name(), 1);
    }
}
