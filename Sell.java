package com.smp.core;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.EnumMap;
import java.util.Map;

public final class Sell {
    private final Map<Material, Double> prices = new EnumMap<>(Material.class);

    public void load(FileConfiguration c) {
        prices.clear();
        ConfigurationSection s = c.getConfigurationSection("vender");
        if (s == null) return;
        for (String k : s.getKeys(false)) {
            Material m = Material.matchMaterial(k);
            if (m != null) prices.put(m, s.getDouble(k));
        }
    }

    /** Preço do item; se não estiver na lista usa o preço padrão (vender-padrao no config). */
    public double priceOf(Material m) {
        Double v = prices.get(m);
        if (v != null) return v;
        return SMPPlugin.get().getConfig().getDouble("vender-padrao", 1.0);
    }

    /** Vende qualquer item (inclusive encantado/nomeado), menos a picareta 3x3 e shulker com conteúdo. */
    public boolean sellable(ItemStack it) {
        if (it == null || it.getType().isAir()) return false;
        if (SMPPlugin.get().pick().isPick(it)) return false;
        if (it.getType().name().endsWith("SHULKER_BOX") && it.hasItemMeta()) return false;
        return priceOf(it.getType()) > 0;
    }

    public double rawValue(ItemStack it) {
        return priceOf(it.getType()) * it.getAmount();
    }

    /** Aplica bônus do rank e paga. Retorna o valor pago. */
    public long pay(Player p, PlayerData d, double raw) {
        double glob = SMPPlugin.get().getConfig().getDouble("venda-multiplicador", 1.0);
        long total = (long) Math.floor(raw * glob * (1.0 + d.rank.sellBonus() / 100.0));
        d.money += total;
        d.sellEarned += total;
        return total;
    }

    /** Vende o item da mão. */
    public void sellHand(Player p, PlayerData d) {
        ItemStack it = p.getInventory().getItemInMainHand();
        if (!sellable(it)) {
            p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&cEsse item não pode ser vendido (ou o preço está em 0)."));
            return;
        }
        int n = it.getAmount();
        long total = pay(p, d, rawValue(it));
        p.getInventory().setItemInMainHand(null);
        done(p, d, n, total);
    }

    /** Vende tudo que for vendável no inventário. */
    public void sellAll(Player p, PlayerData d) {
        PlayerInventory inv = p.getInventory();
        double raw = 0;
        int n = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack it = inv.getItem(i);
            if (sellable(it)) {
                raw += rawValue(it);
                n += it.getAmount();
                inv.setItem(i, null);
            }
        }
        if (n == 0) {
            p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&cNada vendável no seu inventário."));
            return;
        }
        done(p, d, n, pay(p, d, raw));
    }

    public void done(Player p, PlayerData d, int items, long total) {
        String bonus = d.rank.sellBonus() > 0 ? " &7(bônus " + d.rank.colored() + "&7 +" + (int) d.rank.sellBonus() + "%)" : "";
        p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&aVocê vendeu &f" + items + " itens &apor &f" + Money.full(total) + bonus));
    }
}
