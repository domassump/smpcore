package com.smp.core;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Assinaturas temporárias (VIP/PLUS/ELITE) que o admin dá por um tempo escolhido. */
public final class Vip {
    private static final Pattern DUR = Pattern.compile("^(\\d+)(meses|mes|min|anos|ano|dias|sem|m|h|d|w)$");
    private final SMPPlugin pl;

    public Vip(SMPPlugin pl) {
        this.pl = pl;
    }

    /** "30d", "12h", "90min", "2sem", "1mes", "1ano", "perm" -> milissegundos. 0 = permanente, -1 = inválido. */
    public static long parseDuration(String s) {
        if (s == null) return -1;
        String t = s.toLowerCase(Locale.ROOT).trim();
        if (t.equals("perm") || t.equals("permanente") || t.equals("forever") || t.equals("sempre")) return 0;
        Matcher m = DUR.matcher(t);
        if (!m.matches()) return -1;
        long n;
        try {
            n = Long.parseLong(m.group(1));
        } catch (NumberFormatException e) {
            return -1;
        }
        if (n <= 0 || n > 100000) return -1;
        return switch (m.group(2)) {
            case "m", "min" -> n * 60_000L;
            case "h" -> n * 3_600_000L;
            case "d", "dias" -> n * 86_400_000L;
            case "w", "sem" -> n * 7 * 86_400_000L;
            case "mes", "meses" -> n * 30 * 86_400_000L;
            case "ano", "anos" -> n * 365 * 86_400_000L;
            default -> -1;
        };
    }

    public String remainingText(PlayerData d) {
        if (d.rank == Rank.NORMAL) return "&8Nenhuma";
        if (d.rankExpires == 0) return "&aPermanente";
        long left = Math.max(0, (d.rankExpires - System.currentTimeMillis()) / 1000);
        return "&e" + Money.timeLong(left);
    }

    /** durationMs: 0 = permanente. */
    public void give(CommandSender admin, PlayerData d, Rank r, long durationMs) {
        long now = System.currentTimeMillis();
        if (r == Rank.NORMAL) {
            remove(admin, d);
            return;
        }
        if (durationMs > 0 && d.rank == r && d.rankExpires == 0) {
            admin.sendMessage(Txt.c(SMPPlugin.PREFIX + "&e" + d.name + " &cjá tem " + r.colored() + " &cpermanente."));
            return;
        }
        if (durationMs == 0) {
            d.rank = r;
            d.rankExpires = 0;
        } else {
            long base = (d.rank == r && d.rankExpires > now) ? d.rankExpires : now;   // mesmo rank: soma o tempo
            d.rank = r;
            d.rankExpires = base + durationMs;
        }
        admin.sendMessage(Txt.c(SMPPlugin.PREFIX + "&a" + d.name + " agora é " + r.colored() + " &a(" + remainingText(d) + "&a)"));
        Player t = Bukkit.getPlayer(d.id);
        if (t != null) {
            t.sendMessage(Txt.c(SMPPlugin.PREFIX + "&aVocê recebeu o rank " + r.colored() + "&a! Assinatura: " + remainingText(d)));
            t.playSound(t.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        }
    }

    public void remove(CommandSender admin, PlayerData d) {
        d.rank = Rank.NORMAL;
        d.rankExpires = 0;
        admin.sendMessage(Txt.c(SMPPlugin.PREFIX + "&a" + d.name + " voltou para o rank Normal."));
        Player t = Bukkit.getPlayer(d.id);
        if (t != null) t.sendMessage(Txt.c(SMPPlugin.PREFIX + "&eSeu rank voltou para Normal."));
    }

    /** Confere assinaturas vencidas (online e offline). */
    public void tick() {
        long now = System.currentTimeMillis();
        for (PlayerData d : pl.data().all()) {
            if (d.rank != Rank.NORMAL && d.rankExpires > 0 && now >= d.rankExpires) {
                Rank old = d.rank;
                d.rank = Rank.NORMAL;
                d.rankExpires = 0;
                pl.getLogger().info("Assinatura " + old.name() + " de " + d.name + " expirou.");
                Player t = Bukkit.getPlayer(d.id);
                if (t != null) t.sendMessage(Txt.c(SMPPlugin.PREFIX + "&cSua assinatura " + old.colored() + " &cexpirou. Você voltou para o rank Normal."));
            }
        }
    }
}
