package com.smp.core;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Menus {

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

    // ------------------------------------------------------------ LOJA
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
                icon = new ItemStack(e.material(), Math.max(1, Math.min(e.quantity(), 64)));
                ItemMeta meta = icon.getItemMeta();
                lore.add("&7Quantidade: &f" + e.quantity());
                lore.add("&7Preço: &a" + Money.full(e.price()));
                lore.add("");
                lore.add("&eClique para comprar");
                List<net.kyori.adventure.text.Component> l = new ArrayList<>();
                for (String s : lore) l.add(Txt.item(s));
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

    // ------------------------------------------------------------ VENDER
    public static void openSell(Player p) {
        SellHolder h = new SellHolder();
        Inventory inv = Bukkit.createInventory(h, 54, Txt.c("&8Vender itens &7(feche para vender)"));
        h.inv = inv;
        p.openInventory(inv);
        p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&7Coloque os itens e &efeche o menu&7 para vender. Itens sem valor voltam para você."));
    }

    // ------------------------------------------------------------ KITS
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
