package com.smp.core;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Leilão (/ah) - jogadores anunciam o item da mão com /vender <preço>. */
public final class Ah {

    public static final class Listing {
        public final String id;
        public final UUID seller;
        public final String sellerName;
        public final long price;
        public final long created;
        public final ItemStack item;

        Listing(String id, UUID seller, String sellerName, long price, long created, ItemStack item) {
            this.id = id;
            this.seller = seller;
            this.sellerName = sellerName;
            this.price = price;
            this.created = created;
            this.item = item;
        }
    }

    private final SMPPlugin pl;
    private final File file;
    private final Random rnd = new Random();
    private final Map<String, Listing> listings = new LinkedHashMap<>();
    private final Map<UUID, List<ItemStack>> pending = new HashMap<>();

    public Ah(SMPPlugin pl) {
        this.pl = pl;
        this.file = new File(pl.getDataFolder(), "leiloes.yml");
    }

    private static String enc(ItemStack it) {
        return Base64.getEncoder().encodeToString(it.serializeAsBytes());
    }

    private static ItemStack dec(String s) {
        try {
            return ItemStack.deserializeBytes(Base64.getDecoder().decode(s));
        } catch (Exception e) {
            return null;
        }
    }

    public void load() {
        listings.clear();
        pending.clear();
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection ls = y.getConfigurationSection("listings");
        if (ls != null) {
            for (String id : ls.getKeys(false)) {
                ConfigurationSection s = ls.getConfigurationSection(id);
                if (s == null) continue;
                ItemStack it = dec(s.getString("item", ""));
                if (it == null) continue;
                try {
                    listings.put(id, new Listing(id, UUID.fromString(s.getString("seller", "")), s.getString("name", "?"),
                            s.getLong("price"), s.getLong("created"), it));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        ConfigurationSection ps = y.getConfigurationSection("pending");
        if (ps != null) {
            for (String u : ps.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(u);
                    List<ItemStack> list = new ArrayList<>();
                    for (String b : ps.getStringList(u)) {
                        ItemStack it = dec(b);
                        if (it != null) list.add(it);
                    }
                    if (!list.isEmpty()) pending.put(id, list);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
    }

    public synchronized void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Listing l : listings.values()) {
            String p = "listings." + l.id + ".";
            y.set(p + "seller", l.seller.toString());
            y.set(p + "name", l.sellerName);
            y.set(p + "price", l.price);
            y.set(p + "created", l.created);
            y.set(p + "item", enc(l.item));
        }
        for (Map.Entry<UUID, List<ItemStack>> e : pending.entrySet()) {
            List<String> out = new ArrayList<>();
            for (ItemStack it : e.getValue()) out.add(enc(it));
            y.set("pending." + e.getKey(), out);
        }
        try {
            pl.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException ex) {
            pl.getLogger().severe("Erro ao salvar leiloes.yml: " + ex.getMessage());
        }
    }

    public Listing get(String id) {
        return listings.get(id);
    }

    private int countOf(UUID id) {
        int n = 0;
        for (Listing l : listings.values()) if (l.seller.equals(id)) n++;
        return n;
    }

    private void msg(Player p, String t) {
        p.sendMessage(Txt.c(SMPPlugin.PREFIX + t));
    }

    // ------------------------------------------------------------ anunciar
    public void list(Player p, long price) {
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand == null || hand.getType().isAir()) {
            msg(p, "&cSegure na mão o item que você quer vender.");
            return;
        }
        if (price < 1 || price > 1_000_000_000_000L) {
            msg(p, "&cPreço inválido.");
            return;
        }
        PlayerData d = pl.data().get(p);
        int limit = pl.getConfig().getInt("ah.limite." + d.rank.name().toLowerCase(Locale.ROOT), 5);
        if (countOf(p.getUniqueId()) >= limit) {
            msg(p, "&cVocê já tem &f" + limit + " &canúncios (limite do rank " + d.rank.colored() + "&c). Cancele algum em &f/ah meus&c.");
            return;
        }
        String id = Long.toString(System.currentTimeMillis(), 36) + Integer.toString(rnd.nextInt(1296), 36);
        ItemStack copy = hand.clone();
        p.getInventory().setItemInMainHand(null);
        listings.put(id, new Listing(id, p.getUniqueId(), p.getName(), price, System.currentTimeMillis(), copy));
        save();
        String nome = copy.getAmount() + "x " + Menus.pretty(copy.getType().name());
        msg(p, "&aAnunciado: &f" + nome + " &apor &f" + Money.full(price) + "&a. Veja em &f/ah");
        if (pl.getConfig().getBoolean("ah.anunciar", true)) {
            Bukkit.broadcast(Txt.c(SMPPlugin.PREFIX + "&e" + p.getName() + " &7anunciou &f" + nome + " &7por &a"
                    + Money.full(price) + " &7- use &f/ah"));
        }
    }

    // ------------------------------------------------------------ comprar / cancelar
    public boolean buy(Player p, String id) {
        Listing l = listings.get(id);
        if (l == null) {
            msg(p, "&cEsse anúncio não existe mais.");
            return false;
        }
        if (l.seller.equals(p.getUniqueId())) {
            msg(p, "&cVocê não pode comprar o seu próprio anúncio.");
            return false;
        }
        PlayerData d = pl.data().get(p);
        if (d.money < l.price) {
            msg(p, "&cSaldo insuficiente. Você tem &f" + Money.full(d.money));
            return false;
        }
        d.money -= l.price;
        double tax = pl.getConfig().getDouble("ah.taxa", 5.0);
        long net = l.price - (long) Math.floor(l.price * tax / 100.0);
        PlayerData sd = pl.data().peek(l.seller);
        if (sd != null) sd.money += net;
        listings.remove(id);
        save();
        Items.give(p, l.item.clone());
        String nome = l.item.getAmount() + "x " + Menus.pretty(l.item.getType().name());
        msg(p, "&aVocê comprou &f" + nome + " &apor &f" + Money.full(l.price));
        Player sp = Bukkit.getPlayer(l.seller);
        if (sp != null) {
            msg(sp, "&aSeu anúncio &f" + nome + " &afoi vendido para &f" + p.getName() + " &apor &f"
                    + Money.full(l.price) + " &7(você recebeu " + Money.full(net) + ", taxa " + (int) tax + "%)");
        }
        return true;
    }

    public void cancel(Player p, Listing l) {
        if (!listings.containsKey(l.id)) return;
        boolean owner = l.seller.equals(p.getUniqueId());
        if (!owner && !p.hasPermission("smp.admin")) return;
        listings.remove(l.id);
        if (owner) {
            Items.give(p, l.item.clone());
            msg(p, "&aAnúncio cancelado, o item voltou para você.");
        } else {
            pending.computeIfAbsent(l.seller, k -> new ArrayList<>()).add(l.item);
            msg(p, "&aAnúncio removido (o item vai para o dono).");
        }
        save();
    }

    // ------------------------------------------------------------ expiração
    public void scan() {
        long ttl = pl.getConfig().getLong("ah.horas-expirar", 48) * 3600_000L;
        long now = System.currentTimeMillis();
        boolean changed = false;
        Iterator<Listing> it = listings.values().iterator();
        while (it.hasNext()) {
            Listing l = it.next();
            if (now - l.created >= ttl) {
                it.remove();
                pending.computeIfAbsent(l.seller, k -> new ArrayList<>()).add(l.item);
                changed = true;
            }
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (pending.containsKey(p.getUniqueId())) {
                deliverPending(p);
                changed = true;
            }
        }
        if (changed) save();
    }

    public void deliverPending(Player p) {
        List<ItemStack> list = pending.remove(p.getUniqueId());
        if (list == null || list.isEmpty()) return;
        for (ItemStack it : list) Items.give(p, it);
        msg(p, "&eVocê recebeu &f" + list.size() + " &eitem(ns) de anúncios expirados/cancelados.");
        save();
    }

    // ------------------------------------------------------------ menu
    public void open(Player p, int page, String filter, boolean mine) {
        List<Listing> all = new ArrayList<>();
        String f = filter == null ? "" : filter.toLowerCase(Locale.ROOT).trim().replace(' ', '_');
        for (Listing l : listings.values()) {
            if (mine && !l.seller.equals(p.getUniqueId())) continue;
            if (!f.isEmpty() && !l.item.getType().name().toLowerCase(Locale.ROOT).contains(f)) continue;
            all.add(l);
        }
        all.sort((a, b) -> Long.compare(b.created, a.created));
        int pages = Math.max(1, (all.size() + 44) / 45);
        int pg = Math.max(0, Math.min(page, pages - 1));

        Menus.AhHolder h = new Menus.AhHolder(pg, filter, mine);
        Inventory inv = Bukkit.createInventory(h, 54, Txt.c(mine ? "&8Meus anúncios" : "&8Leilão &7(/vender <preço>)"));
        h.inv = inv;

        long ttl = pl.getConfig().getLong("ah.horas-expirar", 48) * 3600_000L;
        long now = System.currentTimeMillis();
        for (int i = 0; i < 45; i++) {
            int idx = pg * 45 + i;
            if (idx >= all.size()) break;
            Listing l = all.get(idx);
            ItemStack icon = l.item.clone();
            ItemMeta m = icon.getItemMeta();
            List<Component> lore = m.lore() == null ? new ArrayList<>() : new ArrayList<>(m.lore());
            lore.add(Txt.item(""));
            lore.add(Txt.item("&7Vendedor: &f" + l.sellerName));
            lore.add(Txt.item("&7Preço: &a" + Money.full(l.price)));
            lore.add(Txt.item("&7Expira em: &f" + Money.time(Math.max(0, (l.created + ttl - now) / 1000))));
            lore.add(Txt.item(l.seller.equals(p.getUniqueId()) ? "&eClique para cancelar e pegar de volta" : "&eClique para comprar"));
            m.lore(lore);
            icon.setItemMeta(m);
            inv.setItem(i, icon);
            h.slots.put(i, l.id);
        }
        if (pg > 0) inv.setItem(45, Items.icon(Material.ARROW, "&e< Página anterior", List.of()));
        if (pg < pages - 1) inv.setItem(53, Items.icon(Material.ARROW, "&ePróxima página >", List.of()));
        inv.setItem(49, Items.icon(Material.PAPER, "&7Página &f" + (pg + 1) + "&7/&f" + pages,
                List.of("&7" + all.size() + " anúncio(s)", "&7Filtro: &f" + (f.isEmpty() ? "nenhum" : f))));
        inv.setItem(50, Items.icon(mine ? Material.ENDER_CHEST : Material.CHEST, mine ? "&6Ver todos os anúncios" : "&6Meus anúncios",
                List.of("&7Clique para alternar")));
        p.openInventory(inv);
    }
}
