package com.smp.core;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Menus {

    // ============================================================ holders
    public static final class ShopHolder implements InventoryHolder {
        public final String category;                       // null = menu principal
        public final Map<Integer, String> catSlots = new HashMap<>();
        public final Map<Integer, Shop.Entry> slots = new HashMap<>();
        public Inventory inv;

        ShopHolder(String category) {
            this.category = category;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    public static final class SellHolder implements InventoryHolder {
        public Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    public static final class KitHolder implements InventoryHolder {
        public final Map<Integer, String> slots = new HashMap<>();
        public Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    public static final class RtpHolder implements InventoryHolder {
        public Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    public static final class ProfileHolder implements InventoryHolder {
        public Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    public static final class AfkHolder implements InventoryHolder {
        public final Map<Integer, EntityType> slots = new HashMap<>();
        public Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    public static final class AhHolder implements InventoryHolder {
        public final int page;
        public final String filter;
        public final boolean mine;
        public final Map<Integer, String> slots = new HashMap<>();
        public Inventory inv;

        public AhHolder(int page, String filter, boolean mine) {
            this.page = page;
            this.filter = filter;
            this.mine = mine;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    /** Tela "quantos você quer?" + "quer realmente comprar?" (loja e leilão). */
    public static final class BuyHolder implements InventoryHolder {
        public final String category;       // categoria da loja (para voltar)
        public final Shop.Entry entry;      // item da loja (ou null)
        public final Ah.Listing listing;    // anúncio do leilão (ou null)
        public final int ahPage;
        public final boolean selector;      // tem botões de quantidade?
        public final int max;
        public final double unit;
        public int qty = 1;
        public Inventory inv;

        BuyHolder(String category, Shop.Entry entry, Ah.Listing listing, int ahPage, boolean selector, int max) {
            this.category = category;
            this.entry = entry;
            this.listing = listing;
            this.ahPage = ahPage;
            this.selector = selector;
            this.max = Math.max(1, max);
            this.unit = entry == null ? 0 : (double) entry.price() / Math.max(1, entry.quantity());
        }

        public long total() {
            if (listing != null) return listing.price;
            if (entry.special() != null) return entry.price();
            return Math.max(1, Math.round(unit * qty));
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    // slots da tela de compra
    public static final int B_PREVIEW_SEL = 4, B_MIN = 10, B_ADD1 = 11, B_ADD8 = 12, B_ADD32 = 13, B_ADD64 = 14, B_MAX = 16,
            B_CANCEL_SEL = 29, B_CONFIRM_SEL = 33;
    public static final int B_PREVIEW = 13, B_CANCEL = 11, B_CONFIRM = 15;

    private static final int[] GRID = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};

    public static String pretty(String enumName) {
        String[] parts = enumName.toLowerCase(Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.toString();
    }

    /** Quantas unidades desse item cabem no inventário do jogador. */
    public static int capacity(Player p, ItemStack proto) {
        int cap = 0;
        for (ItemStack s : p.getInventory().getStorageContents()) {
            if (s == null || s.getType().isAir()) cap += proto.getMaxStackSize();
            else if (s.isSimilar(proto)) cap += Math.max(0, s.getMaxStackSize() - s.getAmount());
        }
        return cap;
    }

    private static ItemStack btn(Material m, int amount, String name, List<String> lore) {
        ItemStack it = Items.icon(m, name, lore);
        it.setAmount(Math.max(1, Math.min(64, amount)));
        return it;
    }

    // ============================================================ LOJA
    public static void openShop(Player p) {
        SMPPlugin pl = SMPPlugin.get();
        PlayerData d = pl.data().get(p);
        ShopHolder h = new ShopHolder(null);
        Inventory inv = Bukkit.createInventory(h, 36, Txt.c("&8Loja &7| &2" + Money.shortFmt(d.money)));
        h.inv = inv;
        int i = 0;
        for (Shop.Category c : pl.shop().all().values()) {
            if (i >= GRID.length) break;
            inv.setItem(GRID[i], Items.icon(c.icon(), c.name(),
                    List.of("&7" + c.entries().size() + " itens", "", "&eClique para abrir")));
            h.catSlots.put(GRID[i], c.id());
            i++;
        }
        inv.setItem(31, Items.icon(Material.GOLD_INGOT, "&6Seu saldo", List.of("&a" + Money.full(d.money))));
        p.openInventory(inv);
    }

    public static void openCategory(Player p, String id) {
        SMPPlugin pl = SMPPlugin.get();
        Shop.Category c = pl.shop().get(id);
        if (c == null) return;
        PlayerData d = pl.data().get(p);
        ShopHolder h = new ShopHolder(id);
        Inventory inv = Bukkit.createInventory(h, 54, Txt.c("&8Loja &7» " + c.name() + " &7| &2" + Money.shortFmt(d.money)));
        h.inv = inv;
        int slot = 0;
        for (Shop.Entry e : c.entries()) {
            if (slot >= 45) break;
            ItemStack icon;
            List<String> lore = new ArrayList<>();
            if (e.special() != null) {
                lore.add("&7Quebra blocos em área &f3x3");
                lore.add("&7Eficiência V e Fortuna III, inquebrável");
                lore.add("&cSe autodestrói em &f" + pl.getConfig().getLong("picareta.horas", 24) + " horas");
                lore.add("");
                lore.add("&7Preço: &a" + Money.full(e.price()));
                lore.add("&eClique para comprar");
                icon = Items.icon(Material.NETHERITE_PICKAXE, e.name(), lore);
                icon.addUnsafeEnchantment(Enchantment.EFFICIENCY, 5);
            } else {
                icon = Items.build(e);
                icon.setAmount(1);
                ItemMeta meta = icon.getItemMeta();
                List<Component> l = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
                long unit = Math.max(1, Math.round((double) e.price() / Math.max(1, e.quantity())));
                l.add(Txt.item(""));
                l.add(Txt.item("&7Preço: &a" + Money.full(unit) + (e.quantity() > 1 || icon.getMaxStackSize() > 1 ? " &7cada" : "")));
                l.add(Txt.item("&eClique para comprar"));
                meta.lore(l);
                icon.setItemMeta(meta);
            }
            inv.setItem(slot, icon);
            h.slots.put(slot, e);
            slot++;
        }
        inv.setItem(49, Items.icon(Material.ARROW, "&cVoltar", List.of("&7Voltar às categorias")));
        inv.setItem(53, Items.icon(Material.GOLD_INGOT, "&6Seu saldo", List.of("&a" + Money.full(d.money))));
        p.openInventory(inv);
    }

    // ============================================================ COMPRA (quantidade + confirmação)
    public static void openBuy(Player p, String category, Shop.Entry e) {
        SMPPlugin pl = SMPPlugin.get();
        boolean selector = false;
        int max = 1;
        if (e.special() == null) {
            ItemStack proto = Items.build(e);
            if (proto.getMaxDurability() == 0) {          // ferramentas/armaduras: sem seletor de quantidade
                selector = true;
                max = Math.min(capacity(p, proto), pl.getConfig().getInt("loja.maximo-por-compra", 2304));
                if (max <= 0) {
                    p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&cSeu inventário está cheio."));
                    return;
                }
            }
        }
        BuyHolder h = new BuyHolder(category, e, null, 0, selector, max);
        Inventory inv = Bukkit.createInventory(h, selector ? 36 : 27, Txt.c(selector ? "&8Quantos você quer?" : "&8Confirmar compra"));
        h.inv = inv;
        renderBuy(h, p);
        p.openInventory(inv);
    }

    public static void openBuyAh(Player p, Ah.Listing l, int page) {
        BuyHolder h = new BuyHolder(null, null, l, page, false, 1);
        Inventory inv = Bukkit.createInventory(h, 27, Txt.c("&8Confirmar compra"));
        h.inv = inv;
        renderBuy(h, p);
        p.openInventory(inv);
    }

    public static void renderBuy(BuyHolder h, Player p) {
        SMPPlugin pl = SMPPlugin.get();
        PlayerData d = pl.data().get(p);
        Inventory inv = h.inv;
        long total = h.total();

        ItemStack prev;
        String nome;
        int qtyShow;
        if (h.listing != null) {
            prev = h.listing.item.clone();
            nome = pretty(prev.getType().name());
            qtyShow = prev.getAmount();
        } else if (h.entry.special() != null) {
            prev = Items.icon(Material.NETHERITE_PICKAXE, h.entry.name(), List.of());
            nome = "Picareta 3x3";
            qtyShow = 1;
        } else {
            prev = Items.build(h.entry);
            nome = pretty(prev.getType().name());
            qtyShow = h.qty;
            prev.setAmount(Math.max(1, Math.min(h.qty, prev.getMaxStackSize())));
        }
        ItemMeta m = prev.getItemMeta();
        List<Component> lore = m.lore() == null ? new ArrayList<>() : new ArrayList<>(m.lore());
        lore.add(Txt.item(""));
        lore.add(Txt.item("&7Quantidade: &f" + qtyShow));
        lore.add(Txt.item("&7Total: &a" + Money.full(total)));
        lore.add(Txt.item("&7Seu saldo: &f" + Money.full(d.money)));
        m.lore(lore);
        prev.setItemMeta(m);

        ItemStack confirm = Items.icon(Material.LIME_CONCRETE, "&a&lCONFIRMAR COMPRA",
                List.of("&7Você quer realmente comprar?", "&f" + qtyShow + "x " + nome, "&7Total: &a" + Money.full(total),
                        "", "&eClique para confirmar"));
        ItemStack cancel = Items.icon(Material.RED_CONCRETE, "&c&lCANCELAR", List.of("&7Voltar sem comprar"));

        inv.clear();
        if (h.selector) {
            inv.setItem(B_PREVIEW_SEL, prev);
            inv.setItem(B_MIN, btn(Material.RED_STAINED_GLASS_PANE, 1, "&cZerar &7(volta para 1)", List.of()));
            inv.setItem(B_ADD1, btn(Material.LIME_STAINED_GLASS_PANE, 1, "&a+1", List.of("&7Adiciona 1")));
            inv.setItem(B_ADD8, btn(Material.LIME_STAINED_GLASS_PANE, 8, "&a+8", List.of("&7Adiciona 8")));
            inv.setItem(B_ADD32, btn(Material.LIME_STAINED_GLASS_PANE, 32, "&a+32", List.of("&7Adiciona 32")));
            inv.setItem(B_ADD64, btn(Material.LIME_STAINED_GLASS_PANE, 64, "&a+64", List.of("&7Adiciona 64")));
            inv.setItem(B_MAX, btn(Material.GOLD_BLOCK, 1, "&6Máximo &7(" + h.max + ")", List.of("&7O que cabe no inventário")));
            inv.setItem(B_CANCEL_SEL, cancel);
            inv.setItem(B_CONFIRM_SEL, confirm);
        } else {
            inv.setItem(B_PREVIEW, prev);
            inv.setItem(B_CANCEL, cancel);
            inv.setItem(B_CONFIRM, confirm);
        }
    }

    // ============================================================ RTP
    public static void openRtp(Player p) {
        RtpHolder h = new RtpHolder();
        Inventory inv = Bukkit.createInventory(h, 27, Txt.c("&8RTP &7- escolha o mundo"));
        h.inv = inv;
        inv.setItem(11, Items.icon(Material.GRASS_BLOCK, "&a&lMundo normal", List.of("&7Teleporte aleatório", "", "&eClique para ir")));
        inv.setItem(13, Items.icon(Material.NETHERRACK, "&c&lNether", List.of("&7Teleporte aleatório", "", "&eClique para ir")));
        inv.setItem(15, Items.icon(Material.END_STONE, "&d&lEnd", List.of("&7Teleporte aleatório (ilhas externas)", "", "&eClique para ir")));
        p.openInventory(inv);
    }

    // ============================================================ PERFIL
    public static void openProfile(Player viewer, PlayerData d) {
        SMPPlugin pl = SMPPlugin.get();
        ProfileHolder h = new ProfileHolder();
        Inventory inv = Bukkit.createInventory(h, 27, Txt.c("&8Perfil &7- &f" + d.name));
        h.inv = inv;
        ItemStack filler = Items.icon(Material.GRAY_STAINED_GLASS_PANE, "&r", List.of());
        for (int i = 0; i < 27; i++) inv.setItem(i, filler);

        String tempo = Money.timeLong(d.playSeconds);
        String assin = pl.vip().remainingText(d);
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta sm = (SkullMeta) head.getItemMeta();
        sm.setOwningPlayer(Bukkit.getOfflinePlayer(d.id));
        sm.displayName(Txt.item(d.rank.tag() + "&f&l" + d.name));
        List<Component> lore = new ArrayList<>();
        lore.add(Txt.item(""));
        lore.add(Txt.item("&7Tempo jogado: &f" + tempo));
        lore.add(Txt.item("&7Money: &a" + Money.full(d.money)));
        lore.add(Txt.item("&7Rank: " + d.rank.colored()));
        lore.add(Txt.item("&7Assinatura: " + assin));
        lore.add(Txt.item("&7Pontos AFK: &b" + d.afkPoints));
        sm.lore(lore);
        head.setItemMeta(sm);
        inv.setItem(13, head);

        inv.setItem(11, Items.icon(Material.CLOCK, "&eTempo jogado", List.of("&f" + tempo)));
        inv.setItem(15, Items.icon(Material.GOLD_INGOT, "&6Money", List.of("&a" + Money.full(d.money))));
        inv.setItem(22, Items.icon(Material.NAME_TAG, "&dAssinatura", List.of("&7Rank: " + d.rank.colored(), "&7Tempo: " + assin)));
        viewer.openInventory(inv);
    }

    // ============================================================ LOJA AFK
    public static void openAfkShop(Player p) {
        SMPPlugin pl = SMPPlugin.get();
        PlayerData d = pl.data().get(p);
        int cost = pl.getConfig().getInt("afk.custo-spawner", 100);
        AfkHolder h = new AfkHolder();
        Inventory inv = Bukkit.createInventory(h, 36, Txt.c("&8Loja AFK &7| &b" + d.afkPoints + " pontos"));
        h.inv = inv;
        int i = 0;
        for (String name : pl.getConfig().getStringList("afk.spawners")) {
            if (i >= GRID.length) break;
            EntityType t = Afk.type(name);
            if (t == null) continue;
            Material egg = Material.matchMaterial(t.getKey().getKey().toUpperCase(Locale.ROOT) + "_SPAWN_EGG");
            if (egg == null) egg = Material.SPAWNER;
            inv.setItem(GRID[i], Items.icon(egg, "&6Spawner de " + pretty(t.getKey().getKey()),
                    List.of("&7Custo: &b" + cost + " pontos", "&7Seus pontos: &f" + d.afkPoints, "",
                            d.afkPoints >= cost ? "&eClique para trocar" : "&cPontos insuficientes")));
            h.slots.put(GRID[i], t);
            i++;
        }
        inv.setItem(31, Items.icon(Material.CLOCK, "&bComo ganhar pontos",
                List.of("&7Fique na área &f/afk", "&7+1 ponto por minuto")));
        p.openInventory(inv);
    }

    // ============================================================ VENDER
    public static void openSell(Player p) {
        SellHolder h = new SellHolder();
        Inventory inv = Bukkit.createInventory(h, 54, Txt.c("&8Vender itens &7(feche para vender)"));
        h.inv = inv;
        p.openInventory(inv);
        p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&7Coloque os itens e &efeche o menu&7 para vender. Qualquer item pode ser vendido."));
    }

    // ============================================================ KITS
    public static void openKits(Player p) {
        SMPPlugin pl = SMPPlugin.get();
        PlayerData d = pl.data().get(p);
        KitHolder h = new KitHolder();
        Inventory inv = Bukkit.createInventory(h, 36, Txt.c("&8Kits e Missões"));
        h.inv = inv;
        int i = 0;
        for (KitManager.Kit k : pl.kits().all().values()) {
            if (i >= GRID.length) break;
            List<String> lore = new ArrayList<>();
            lore.add("&7Rank mínimo: " + k.rank().colored());
            if (k.money() > 0) lore.add("&7Dinheiro: &a" + Money.full(k.money()));
            lore.add("&7Itens:");
            for (String spec : k.items()) {
                ItemStack it = Items.parse(spec);
                if (it != null) lore.add(" &8- &f" + it.getAmount() + "x " + pretty(it.getType().name()));
            }
            if (!k.missions().isEmpty()) {
                lore.add("&7Missões:");
                for (String mid : k.missions()) {
                    Missions.Def m = pl.missions().get(mid);
                    if (m == null) continue;
                    long pr = pl.missions().progress(d, m);
                    boolean ok = pr >= m.amount();
                    lore.add((ok ? " &a✔ " : " &c✘ ") + "&f" + m.name() + " &7(" + pr + "/" + m.amount() + ")");
                }
            }
            lore.add("");
            lore.add(pl.kits().status(d, k));
            inv.setItem(GRID[i], Items.icon(k.icon(), k.name(), lore));
            h.slots.put(GRID[i], k.id());
            i++;
        }
        p.openInventory(inv);
    }

    private Menus() {}
}
