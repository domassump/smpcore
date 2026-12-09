package com.smp.core;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Shop {
    public record Entry(Material material, int quantity, long price, String special, String name,
                        String enchants, String potion) {}

    public record Category(String id, String name, Material icon, List<Entry> entries) {}

    private final Map<String, Category> cats = new LinkedHashMap<>();

    public void load(FileConfiguration c) {
        cats.clear();
        ConfigurationSection s = c.getConfigurationSection("loja.categorias");
        if (s == null) return;
        for (String id : s.getKeys(false)) {
            ConfigurationSection cs = s.getConfigurationSection(id);
            if (cs == null) continue;
            Material icon = Material.matchMaterial(cs.getString("icone", "CHEST"));
            if (icon == null) icon = Material.CHEST;
            List<Entry> list = new ArrayList<>();
            for (Map<?, ?> m : cs.getMapList("itens")) {
                Object special = m.get("especial");
                Object item = m.get("item");
                Object qty = m.get("quantidade");
                Object price = m.get("preco");
                Object name = m.get("nome");
                if (price == null) continue;
                long pr = Long.parseLong(String.valueOf(price));
                if (special != null) {
                    list.add(new Entry(Material.NETHERITE_PICKAXE, 1, pr, String.valueOf(special).toUpperCase(),
                            name == null ? "&6&lPicareta 3x3" : String.valueOf(name), null, null));
                    continue;
                }
                if (item == null) continue;
                Material mat = Material.matchMaterial(String.valueOf(item));
                if (mat == null) continue;
                int q = qty == null ? 1 : Integer.parseInt(String.valueOf(qty));
                Object enc = m.get("encantos");
                Object pot = m.get("pocao");
                list.add(new Entry(mat, q, pr, null, null,
                        enc == null ? null : String.valueOf(enc), pot == null ? null : String.valueOf(pot)));
            }
            cats.put(id, new Category(id, cs.getString("nome", id), icon, list));
        }
    }

    public Map<String, Category> all() {
        return cats;
    }

    public Category get(String id) {
        return cats.get(id);
    }
}
