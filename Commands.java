package com.smp.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Commands implements CommandExecutor, TabCompleter {
    private final SMPPlugin pl;

    public Commands(SMPPlugin pl) {
        this.pl = pl;
    }

    private void msg(CommandSender s, String t) {
        s.sendMessage(Txt.c(SMPPlugin.PREFIX + t));
    }

    private Player player(CommandSender s) {
        if (s instanceof Player p) return p;
        msg(s, "&cApenas jogadores podem usar esse comando.");
        return null;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        switch (cmd.getName().toLowerCase(Locale.ROOT)) {
            case "money" -> money(s, a);
            case "pay" -> pay(s, a);
            case "eco" -> eco(s, a);
            case "rank" -> rank(s, a);
            case "sethome" -> setHome(s, a);
            case "home" -> home(s, a);
            case "delhome" -> delHome(s, a);
            case "homes" -> homes(s);
            case "shop" -> {
                Player p = player(s);
                if (p != null) Menus.openShop(p);
            }
            case "sell" -> sell(s, a);
            case "kit" -> kit(s, a);
            case "smp" -> smp(s, a);
            case "spawn" -> spawn(s);
            case "rtp" -> {
                Player p = player(s);
                if (p != null) Menus.openRtp(p);
            }
            case "ah" -> ah(s, a);
            case "perfil" -> perfil(s, a);
            case "afk" -> afk(s, a);
            case "vip" -> vip(s, a);
            case "vender" -> venderAh(s, a);
            case "pvp" -> {
                Player p = player(s);
                if (p != null) Menus.openCategory(p, "pvp");
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------ dinheiro
    private void money(CommandSender s, String[] a) {
        if (a.length == 0) {
            Player p = player(s);
            if (p == null) return;
            msg(s, "&7Seu saldo: &a" + Money.full(pl.data().get(p).money));
            return;
        }
        PlayerData d = pl.data().byName(a[0]);
        if (d == null) {
            msg(s, "&cJogador não encontrado.");
            return;
        }
        msg(s, "&7Saldo de &f" + d.name + "&7: &a" + Money.full(d.money));
    }

    private void pay(CommandSender s, String[] a) {
        Player p = player(s);
        if (p == null) return;
        if (a.length < 2) {
            msg(s, "&cUse: /pay <jogador> <valor>  (aceita 10k, 1.5m...)");
            return;
        }
        Player t = Bukkit.getPlayerExact(a[0]);
        if (t == null) {
            msg(s, "&cEsse jogador não está online.");
            return;
        }
        if (t.equals(p)) {
            msg(s, "&cVocê não pode pagar a si mesmo.");
            return;
        }
        long amt = Money.parse(a[1]);
        if (amt <= 0) {
            msg(s, "&cValor inválido.");
            return;
        }
        PlayerData d = pl.data().get(p);
        if (d.money < amt) {
            msg(s, "&cSaldo insuficiente.");
            return;
        }
        PlayerData td = pl.data().get(t);
        d.money -= amt;
        td.money += amt;
        msg(p, "&aVocê enviou &f" + Money.full(amt) + " &apara &f" + t.getName());
        msg(t, "&aVocê recebeu &f" + Money.full(amt) + " &ade &f" + p.getName());
    }

    private void eco(CommandSender s, String[] a) {
        if (!s.hasPermission("smp.admin")) {
            msg(s, "&cSem permissão.");
            return;
        }
        if (a.length < 3) {
            msg(s, "&cUse: /eco <give|take|set> <jogador> <valor>");
            return;
        }
        PlayerData d = pl.data().byName(a[1]);
        long v = Money.parse(a[2]);
        if (d == null || v < 0) {
            msg(s, "&cJogador ou valor inválido.");
            return;
        }
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "give" -> d.money += v;
            case "take" -> d.money = Math.max(0, d.money - v);
            case "set" -> d.money = v;
            default -> {
                msg(s, "&cUse give, take ou set.");
                return;
            }
        }
        msg(s, "&aSaldo de &f" + d.name + "&a agora: &f" + Money.full(d.money));
    }

    // ------------------------------------------------------------ ranks
    private void rank(CommandSender s, String[] a) {
        if (a.length >= 1 && a[0].equalsIgnoreCase("set")) {
            if (!s.hasPermission("smp.admin")) {
                msg(s, "&cSem permissão.");
                return;
            }
            if (a.length < 3) {
                msg(s, "&cUse: /rank set <jogador> <normal|vip|plus|elite>");
                return;
            }
            PlayerData d = pl.data().byName(a[1]);
            Rank r = Rank.parse(a[2]);
            if (d == null || r == null) {
                msg(s, "&cJogador ou rank inválido.");
                return;
            }
            d.rank = r;
            d.rankExpires = 0;
            msg(s, "&aRank de &f" + d.name + " &aagora é " + r.colored());
            Player t = Bukkit.getPlayerExact(d.name);
            if (t != null) msg(t, "&aSeu rank agora é " + r.colored() + "&a!");
            return;
        }
        msg(s, "&6Ranks:");
        for (Rank r : Rank.values()) {
            s.sendMessage(Txt.c(" " + r.colored() + " &8- &f" + r.homes() + " homes&7, &fbônus de venda +" + (int) r.sellBonus() + "%"));
        }
        if (s instanceof Player p) msg(s, "&7Seu rank: " + pl.data().get(p).rank.colored());
    }

    // ------------------------------------------------------------ homes
    private static String ser(Location l) {
        return l.getWorld().getName() + ";" + l.getX() + ";" + l.getY() + ";" + l.getZ() + ";" + l.getYaw() + ";" + l.getPitch();
    }

    private static Location de(String s) {
        String[] p = s.split(";");
        if (p.length < 6) return null;
        World w = Bukkit.getWorld(p[0]);
        if (w == null) return null;
        try {
            return new Location(w, Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]),
                    Float.parseFloat(p[4]), Float.parseFloat(p[5]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String homeName(String[] a) {
        return a.length == 0 ? "home" : a[0].toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
    }

    private void setHome(CommandSender s, String[] a) {
        Player p = player(s);
        if (p == null) return;
        PlayerData d = pl.data().get(p);
        String name = homeName(a);
        if (name.isEmpty() || name.length() > 16) {
            msg(s, "&cNome inválido (até 16 letras/números).");
            return;
        }
        if (!d.homes.containsKey(name) && d.homes.size() >= d.rank.homes()) {
            msg(s, "&cVocê atingiu o limite de &f" + d.rank.homes() + " homes &cdo rank " + d.rank.colored()
                    + "&c. Apague uma com /delhome ou suba de rank.");
            return;
        }
        d.homes.put(name, ser(p.getLocation()));
        msg(s, "&aHome &f" + name + " &adefinida! (" + d.homes.size() + "/" + d.rank.homes() + ")");
    }

    private void home(CommandSender s, String[] a) {
        Player p = player(s);
        if (p == null) return;
        PlayerData d = pl.data().get(p);
        if (d.homes.isEmpty()) {
            msg(s, "&cVocê não tem homes. Use /sethome.");
            return;
        }
        String name;
        if (a.length > 0) {
            name = homeName(a);
        } else if (d.homes.containsKey("home")) {
            name = "home";
        } else if (d.homes.size() == 1) {
            name = d.homes.keySet().iterator().next();
        } else {
            msg(s, "&7Suas homes: &f" + String.join("&7, &f", d.homes.keySet()) + " &7(use /home <nome>)");
            return;
        }
        String raw = d.homes.get(name);
        Location dest = raw == null ? null : de(raw);
        if (dest == null) {
            msg(s, "&cHome não encontrada.");
            return;
        }
        int sec = pl.getConfig().getInt("home.espera-segundos", 3);
        final Location start = p.getLocation();
        msg(s, "&7Teleportando em &f" + sec + "s&7... não se mova!");
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (!p.isOnline()) return;
            Location now = p.getLocation();
            if (now.getWorld() != start.getWorld() || now.distanceSquared(start) > 1.5) {
                msg(p, "&cTeleporte cancelado, você se mexeu.");
                return;
            }
            p.teleportAsync(dest);
            msg(p, "&aTeleportado para &f" + name + "&a!");
        }, sec * 20L);
    }

    private void delHome(CommandSender s, String[] a) {
        Player p = player(s);
        if (p == null) return;
        if (a.length == 0) {
            msg(s, "&cUse: /delhome <nome>");
            return;
        }
        PlayerData d = pl.data().get(p);
        String name = homeName(a);
        if (d.homes.remove(name) == null) msg(s, "&cHome não encontrada.");
        else msg(s, "&aHome &f" + name + " &aapagada.");
    }

    private void homes(CommandSender s) {
        Player p = player(s);
        if (p == null) return;
        PlayerData d = pl.data().get(p);
        msg(s, "&7Homes (&f" + d.homes.size() + "&7/&f" + d.rank.homes() + "&7): &f"
                + (d.homes.isEmpty() ? "nenhuma" : String.join("&7, &f", d.homes.keySet())));
    }

    // ------------------------------------------------------------ spawn (lobby)
    private void spawn(CommandSender s) {
        Player p = player(s);
        if (p == null) return;
        Location dest = pl.lobby().location();
        if (dest == null) dest = Bukkit.getWorlds().get(0).getSpawnLocation();
        final Location target = dest;
        int sec = pl.getConfig().getInt("spawn.espera-segundos", 3);
        final Location start = p.getLocation();
        msg(s, "&7Indo para o lobby em &f" + sec + "s&7... não se mova!");
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (!p.isOnline()) return;
            Location now = p.getLocation();
            if (now.getWorld() != start.getWorld() || now.distanceSquared(start) > 1.5) {
                msg(p, "&cTeleporte cancelado, você se mexeu.");
                return;
            }
            p.teleportAsync(target);
            pl.lobby().welcome(p);
        }, sec * 20L);
    }

    // ------------------------------------------------------------ perfil / afk / vip
    private void perfil(CommandSender s, String[] a) {
        Player p = player(s);
        if (p == null) return;
        PlayerData d = a.length == 0 ? pl.data().get(p) : pl.data().byName(a[0]);
        if (d == null) {
            msg(s, "&cJogador não encontrado.");
            return;
        }
        Menus.openProfile(p, d);
    }

    private void afk(CommandSender s, String[] a) {
        Player p = player(s);
        if (p == null) return;
        if (a.length >= 1 && a[0].equalsIgnoreCase("loja")) {
            Menus.openAfkShop(p);
            return;
        }
        if (a.length >= 1 && (a[0].equalsIgnoreCase("pontos") || a[0].equalsIgnoreCase("saldo"))) {
            msg(s, "&7Seus pontos AFK: &b" + pl.data().get(p).afkPoints);
            return;
        }
        if (a.length >= 1 && a[0].equalsIgnoreCase("sair")) {
            if (pl.afk().inArea(p)) pl.afk().leave(p);
            else msg(s, "&cVocê não está na área AFK.");
            return;
        }
        pl.afk().toggle(p);
    }

    private void vip(CommandSender s, String[] a) {
        if (!s.hasPermission("smp.admin")) {
            msg(s, "&cSem permissão.");
            return;
        }
        if (a.length == 0) {
            msg(s, "&7Use: /vip dar <jogador> <vip|plus|elite|dono> <tempo|perm>  &8(ex.: 30d, 12h, 90min, 1mes, perm)");
            msg(s, "&7     /vip tirar <jogador>   |   /vip ver <jogador>");
            return;
        }
        String sub = a[0].toLowerCase(Locale.ROOT);
        if (a.length < 2) {
            msg(s, "&cFalta o nome do jogador.");
            return;
        }
        PlayerData d = pl.data().byName(a[1]);
        if (d == null) {
            msg(s, "&cJogador não encontrado (ele precisa já ter entrado no servidor).");
            return;
        }
        switch (sub) {
            case "dar", "give" -> {
                if (a.length < 4) {
                    msg(s, "&cUse: /vip dar <jogador> <vip|plus|elite|dono> <tempo|perm>");
                    return;
                }
                Rank r = Rank.parse(a[2]);
                long dur = Vip.parseDuration(a[3]);
                if (r == null || r == Rank.NORMAL) {
                    msg(s, "&cRank inválido. Use vip, plus, elite ou dono.");
                    return;
                }
                if (dur < 0) {
                    msg(s, "&cTempo inválido. Exemplos: 30d, 12h, 90min, 2sem, 1mes, 1ano ou perm.");
                    return;
                }
                pl.vip().give(s, d, r, dur);
            }
            case "tirar", "remove" -> pl.vip().remove(s, d);
            case "ver", "info" -> msg(s, "&f" + d.name + "&7: " + d.rank.colored() + " &7- assinatura: " + pl.vip().remainingText(d));
            default -> msg(s, "&cUse dar, tirar ou ver.");
        }
    }

    // ------------------------------------------------------------ leilão
    private void ah(CommandSender s, String[] a) {
        Player p = player(s);
        if (p == null) return;
        if (a.length >= 1 && (a[0].equalsIgnoreCase("vender") || a[0].equalsIgnoreCase("sell"))) {
            listItem(p, a.length > 1 ? a[1] : null);
            return;
        }
        if (a.length >= 1 && a[0].equalsIgnoreCase("meus")) {
            pl.ah().open(p, 0, null, true);
            return;
        }
        pl.ah().open(p, 0, a.length >= 1 ? String.join(" ", a) : null, false);
    }

    private void venderAh(CommandSender s, String[] a) {
        Player p = player(s);
        if (p == null) return;
        listItem(p, a.length > 0 ? a[0] : null);
    }

    private void listItem(Player p, String priceStr) {
        if (priceStr == null) {
            msg(p, "&cUse: /vender <preço>  &7(segure o item na mão; aceita 500, 10k, 1.5m...)");
            return;
        }
        long price = Money.parse(priceStr);
        if (price <= 0) {
            msg(p, "&cPreço inválido. Exemplo: /vender 5000  ou  /vender 10k");
            return;
        }
        pl.ah().list(p, price);
    }

    // ------------------------------------------------------------ vender / kit / admin
    private void sell(CommandSender s, String[] a) {
        Player p = player(s);
        if (p == null) return;
        PlayerData d = pl.data().get(p);
        if (a.length == 0) {
            Menus.openSell(p);
            return;
        }
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "hand", "mao" -> pl.sell().sellHand(p, d);
            case "all", "tudo" -> pl.sell().sellAll(p, d);
            default -> msg(s, "&cUse: /sell (menu), /sell hand ou /sell all.  Para anunciar no leilão use /vender <preço>");
        }
    }

    private void kit(CommandSender s, String[] a) {
        Player p = player(s);
        if (p == null) return;
        if (a.length == 0) {
            Menus.openKits(p);
            return;
        }
        KitManager.Kit k = pl.kits().get(a[0]);
        if (k == null) {
            msg(s, "&cKit não encontrado. Use /kit para ver a lista.");
            return;
        }
        String err = pl.kits().claim(p, pl.data().get(p), k);
        msg(s, err != null ? err : "&aKit &f" + k.name() + " &aresgatado!");
    }

    private void smp(CommandSender s, String[] a) {
        if (!s.hasPermission("smp.admin")) {
            msg(s, "&cSem permissão.");
            return;
        }
        if (a.length == 0) {
            msg(s, "&7Use: /smp reload | save | lobby | givepick <jogador>");
            return;
        }
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                pl.reloadAll();
                msg(s, "&aConfig recarregada.");
            }
            case "save" -> {
                pl.data().save();
                pl.ah().save();
                msg(s, "&aDados salvos.");
            }
            case "lobby" -> {
                pl.lobby().rebuild();
                msg(s, "&aLobby reconstruído.");
            }
            case "givepick" -> {
                Player t = a.length > 1 ? Bukkit.getPlayerExact(a[1]) : (s instanceof Player pp ? pp : null);
                if (t == null) {
                    msg(s, "&cJogador não encontrado.");
                    return;
                }
                Items.give(t, pl.pick().create());
                msg(s, "&aPicareta 3x3 entregue a &f" + t.getName());
            }
            default -> msg(s, "&7Use: /smp reload | save | lobby | givepick <jogador>");
        }
    }

    // ------------------------------------------------------------ tab
    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        List<String> out = new ArrayList<>();
        String n = cmd.getName().toLowerCase(Locale.ROOT);
        if (a.length == 1) {
            switch (n) {
                case "eco" -> out.addAll(List.of("give", "take", "set"));
                case "rank" -> out.add("set");
                case "sell" -> out.addAll(List.of("hand", "all"));
                case "smp" -> out.addAll(List.of("reload", "save", "lobby", "givepick"));
                case "ah" -> out.addAll(List.of("vender", "meus"));
                case "afk" -> out.addAll(List.of("loja", "pontos", "sair"));
                case "vip" -> out.addAll(List.of("dar", "tirar", "ver"));
                case "perfil" -> Bukkit.getOnlinePlayers().forEach(pl2 -> out.add(pl2.getName()));
                case "kit" -> out.addAll(pl.kits().all().keySet());
                case "pay", "money" -> Bukkit.getOnlinePlayers().forEach(pl2 -> out.add(pl2.getName()));
                case "home", "delhome" -> {
                    if (s instanceof Player p) out.addAll(pl.data().get(p).homes.keySet());
                }
                default -> { }
            }
        } else if (a.length == 2 && (n.equals("eco") || n.equals("rank") || (n.equals("smp") && a[0].equalsIgnoreCase("givepick")))) {
            Bukkit.getOnlinePlayers().forEach(pl2 -> out.add(pl2.getName()));
        } else if (a.length == 2 && n.equals("vip")) {
            Bukkit.getOnlinePlayers().forEach(pl2 -> out.add(pl2.getName()));
        } else if (a.length == 3 && n.equals("vip")) {
            out.addAll(List.of("vip", "plus", "elite", "dono"));
        } else if (a.length == 4 && n.equals("vip")) {
            out.addAll(List.of("7d", "30d", "1mes", "perm"));
        } else if (a.length == 3 && n.equals("rank")) {
            for (Rank r : Rank.values()) out.add(r.name().toLowerCase(Locale.ROOT));
        }
        String last = a.length == 0 ? "" : a[a.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(last));
        return out;
    }
}
