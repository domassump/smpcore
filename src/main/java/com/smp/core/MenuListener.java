package com.smp.core;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public final class MenuListener implements Listener {
    private final SMPPlugin pl;

    public MenuListener(SMPPlugin pl) {
        this.pl = pl;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        Inventory top = e.getView().getTopInventory();
        InventoryHolder h = top.getHolder();

        if (h instanceof Menus.ShopHolder sh) {
            e.setCancelled(true);
            if (e.getClickedInventory() == null || e.getClickedInventory() != top) return;
            int slot = e.getSlot();
            if (sh.category == null) {
                String c = sh.catSlots.get(slot);
                if (c != null) Menus.openCategory(p, c);
                return;
            }
            if (slot == 49) {
                Menus.openShop(p);
                return;
            }
            Shop.Entry en = sh.slots.get(slot);
            if (en != null) buy(p, sh, en);
        } else if (h instanceof Menus.KitHolder kh) {
            e.setCancelled(true);
            if (e.getClickedInventory() == null || e.getClickedInventory() != top) return;
            String id = kh.slots.get(e.getSlot());
            if (id == null) return;
            KitManager.Kit k = pl.kits().get(id);
            if (k == null) return;
            PlayerData d = pl.data().get(p);
            String err = pl.kits().claim(p, d, k);
            if (err != null) {
                p.sendMessage(Txt.c(SMPPlugin.PREFIX + err));
                p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            } else {
                p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&aKit &f" + k.name() + " &aresgatado!"));
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            }
            Menus.openKits(p);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        InventoryHolder h = e.getView().getTopInventory().getHolder();
        if (h instanceof Menus.ShopHolder || h instanceof Menus.KitHolder) e.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        Inventory inv = e.getInventory();
        if (!(inv.getHolder() instanceof Menus.SellHolder)) return;
        PlayerData d = pl.data().get(p);
        double raw = 0;
        int n = 0;
        for (ItemStack it : inv.getContents()) {
            if (it == null || it.getType().isAir()) continue;
            if (pl.sell().sellable(it)) {
                raw += pl.sell().rawValue(it);
                n += it.getAmount();
            } else {
                Items.give(p, it);
            }
        }
        inv.clear();
        if (n > 0) {
            long total = pl.sell().pay(p, d, raw);
            pl.sell().done(p, d, n, total);
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
        }
    }

    private void buy(Player p, Menus.ShopHolder sh, Shop.Entry en) {
        PlayerData d = pl.data().get(p);
        if (d.money < en.price()) {
            p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&cSaldo insuficiente. Você tem &f" + Money.full(d.money)));
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        d.money -= en.price();
        if (en.special() != null) {
            Items.give(p, pl.pick().create());
            p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&aVocê comprou a &6Picareta 3x3&a! Ela some em &f"
                    + pl.getConfig().getLong("picareta.horas", 24) + "h&a."));
        } else {
            int left = en.quantity();
            while (left > 0) {
                int n = Math.min(left, en.material().getMaxStackSize());
                Items.give(p, new ItemStack(en.material(), n));
                left -= n;
            }
            p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&aComprou &f" + en.quantity() + "x " + Menus.pretty(en.material().name())
                    + " &apor &f" + Money.full(en.price())));
        }
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
        Menus.openCategory(p, sh.category);
    }
}
