package com.smp.core;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Items {

    /** "MATERIAL:quantidade[:ENCANTO=nivel;ENCANTO=nivel]" */
    public static ItemStack parse(String spec) {
        String[] p = spec.trim().split(":");
        Material m = Material.matchMaterial(p[0]);
        if (m == null || m.isAir()) return null;
        int amt = 1;
        if (p.length > 1) {
            try {
                amt = Math.max(1, Integer.parseInt(p[1].trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        ItemStack it = new ItemStack(m, amt);
        if (p.length > 2) applyEnchants(it, p[2]);
        return it;
    }

    /** "ENCANTO=nivel;ENCANTO=nivel" */
    public static void applyEnchants(ItemStack it, String spec) {
        for (String e : spec.split(";")) {
            String[] kv = e.split("=");
            if (kv.length != 2) continue;
            Enchantment en = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(kv[0].trim().toLowerCase()));
            if (en == null) continue;
            try {
                it.addUnsafeEnchantment(en, Integer.parseInt(kv[1].trim()));
            } catch (NumberFormatException ignored) {
            }
        }
    }

    /** Monta o item de uma entrada da loja (com encantos / poção). */
    public static ItemStack build(Shop.Entry e) {
        ItemStack it = new ItemStack(e.material(), Math.max(1, e.quantity()));
        if (e.enchants() != null && !e.enchants().isEmpty()) applyEnchants(it, e.enchants());
        if (e.potion() != null && !e.potion().isEmpty() && it.getItemMeta() instanceof PotionMeta pm) {
            PotionType t = Registry.POTION.get(NamespacedKey.minecraft(e.potion().toLowerCase()));
            if (t != null) {
                pm.setBasePotionType(t);
                it.setItemMeta(pm);
            }
        }
        return it;
    }

    public static ItemStack icon(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Txt.item(name));
        List<Component> l = new ArrayList<>();
        for (String s : lore) l.add(Txt.item(s));
        meta.lore(l);
        it.setItemMeta(meta);
        return it;
    }

    /** Entrega itens; o que não couber cai no chão. */
    public static void give(Player p, ItemStack it) {
        Map<Integer, ItemStack> left = p.getInventory().addItem(it);
        for (ItemStack rest : left.values()) p.getWorld().dropItemNaturally(p.getLocation(), rest);
    }

    private Items() {}
}
