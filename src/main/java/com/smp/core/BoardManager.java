package com.smp.core;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Painel lateral (money, tempo, rank...) + dinheiro e rank em cima da cabeça. */
public final class BoardManager {
    private static final int LINES = 7;
    private final SMPPlugin pl;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();

    public BoardManager(SMPPlugin pl) {
        this.pl = pl;
    }

    private static String teamName(UUID id) {
        return "n" + id.toString().substring(0, 8);
    }

    public void join(Player p) {
        Scoreboard b = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective o = b.registerNewObjective("smp", Criteria.DUMMY, Txt.c(pl.getConfig().getString("placar.titulo", "&6&lSMP")));
        o.setDisplaySlot(DisplaySlot.SIDEBAR);
        o.numberFormat(NumberFormat.blank());
        for (int i = 0; i < LINES; i++) {
            Team t = b.registerNewTeam("l" + i);
            String entry = "\u00a7" + Integer.toHexString(i);
            t.addEntry(entry);
            o.getScore(entry).setScore(LINES - i);
        }
        boards.put(p.getUniqueId(), b);
        p.setScoreboard(b);
        tick();
    }

    public void quit(Player p) {
        boards.remove(p.getUniqueId());
        String tn = teamName(p.getUniqueId());
        for (Scoreboard b : boards.values()) {
            Team t = b.getTeam(tn);
            if (t != null) t.unregister();
        }
    }

    /** Atualiza o painel de todo mundo (chamado a cada segundo). */
    public void tick() {
        int online = Bukkit.getOnlinePlayers().size();
        int max = Bukkit.getMaxPlayers();
        String footer = pl.getConfig().getString("placar.rodape", "&7seu-ip-aqui");

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Scoreboard b = boards.get(viewer.getUniqueId());
            if (b == null) continue;
            PlayerData d = pl.data().get(viewer);

            String[] lines = {
                    "",
                    "&fMoney: &a" + Money.shortFmt(d.money),
                    "&fTempo: &e" + Money.time(d.playSeconds),
                    "&fRank: " + d.rank.colored(),
                    "&fOnline: &b" + online + "&7/" + max,
                    "",
                    footer
            };
            for (int i = 0; i < LINES; i++) {
                Team t = b.getTeam("l" + i);
                if (t != null) t.prefix(Txt.c(lines[i]));
            }

            // nome acima da cabeça: [RANK] Nome [R$ 1,2K]
            for (Player target : Bukkit.getOnlinePlayers()) {
                PlayerData td = pl.data().get(target);
                String tn = teamName(target.getUniqueId());
                Team t = b.getTeam(tn);
                if (t == null) {
                    t = b.registerNewTeam(tn);
                    t.addEntry(target.getName());
                }
                t.prefix(Txt.c(td.rank.tag()));
                t.suffix(Txt.c(" &2[&a" + Money.shortFmt(td.money) + "&2]"));
            }
        }

        for (Player target : Bukkit.getOnlinePlayers()) {
            PlayerData td = pl.data().get(target);
            target.playerListName(Txt.c(td.rank.tag() + "&f" + target.getName()));
        }
    }
}
