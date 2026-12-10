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

    private static boolean locked(InventoryHolder h) {
        return h instanceof Menus.ShopHolder || h instanceof Menus.KitHolder || h instanceof Menus.BuyHolder
                || h instanceof Menus.AhHolder || h instanceof Menus.RtpHolder || h instanceof Menus.ProfileHolder
                || h instanceof Menus.AfkHolder;
    }

    private void click(Player p) {
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        Inventory top = e.getView().getTopInventory();
        InventoryHolder h = top.getHolder();
        if (!locked(h)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() == null || e.getClickedInventory() != top) return;
        int slot = e.getSlot();

        if (h instanceof Menus.ShopHolder sh) {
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
            if (en != null) Menus.openBuy(p, sh.category, en);

        } else if (h instanceof Menus.BuyHolder bh) {
            handleBuy(p, bh, slot);

        } else if (h instanceof Menus.KitHolder kh) {
            String id = kh.slots.get(slot);
            if (id == null) return;
            KitManager.Kit k = pl.kits().get(id);
            if (k == null) return;
            if (pl.combat().blocked(p)) return;
            String err = pl.kits().claim(p, pl.data().get(p), k);
            if (err != null) {
                p.sendMessage(Txt.c(SMPPlugin.PREFIX + err));
                p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            } else {
                p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&aKit &f" + k.name() + " &aresgatado!"));
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            }
            Menus.openKits(p);

        } else if (h instanceof Menus.AhHolder ah) {
            if (slot == 45 && ah.page > 0) {
                pl.ah().open(p, ah.page - 1, ah.filter, ah.mine);
            } else if (slot == 53) {
                pl.ah().open(p, ah.page + 1, ah.filter, ah.mine);
            } else if (slot == 50) {
                pl.ah().open(p, 0, ah.filter, !ah.mine);
            } else {
                String id = ah.slots.get(slot);
                if (id == null) return;
                Ah.Listing l = pl.ah().get(id);
                if (l == null) {
                    pl.ah().open(p, ah.page, ah.filter, ah.mine);
                    return;
                }
                if (l.seller.equals(p.getUniqueId())) {
                    pl.ah().cancel(p, l);
                    pl.ah().open(p, ah.page, ah.filter, ah.mine);
                } else {
                    Menus.openBuyAh(p, l, ah.page);
                }
            }

        } else if (h instanceof Menus.AfkHolder ah2) {
            org.bukkit.entity.EntityType t = ah2.slots.get(slot);
            if (t == null) return;
            pl.afk().exchange(p, t);
            Menus.openAfkShop(p);

        } else if (h instanceof Menus.RtpHolder) {
            String key = slot == 11 ? "overworld" : slot == 13 ? "nether" : slot == 15 ? "end" : null;
            if (key == null) return;
            p.closeInventory();
            pl.rtp().go(p, key);
        }
    }

    // ------------------------------------------------------------ tela de compra
    private void handleBuy(Player p, Menus.BuyHolder h, int slot) {
        boolean cancel, confirm;
        if (h.selector) {
            cancel = slot == Menus.B_CANCEL_SEL;
            confirm = slot == Menus.B_CONFIRM_SEL;
            int before = h.qty;
            switch (slot) {
                case Menus.B_MIN -> h.qty = 1;
                case Menus.B_ADD1 -> h.qty += 1;
                case Menus.B_ADD8 -> h.qty += 8;
                case Menus.B_ADD32 -> h.qty += 32;
                case Menus.B_ADD64 -> h.qty += 64;
                case Menus.B_MAX -> h.qty = h.max;
                default -> { }
            }
            h.qty = Math.max(1, Math.min(h.qty, h.max));
            if (h.qty != before || slot == Menus.B_MIN) {
                click(p);
                Menus.renderBuy(h, p);
                return;
            }
        } else {
            cancel = slot == Menus.B_CANCEL;
            confirm = slot == Menus.B_CONFIRM;
        }

        if (cancel) {
            if (h.listing != null) pl.ah().open(p, h.ahPage, null, false);
            else Menus.openCategory(p, h.category);
            return;
        }
        if (!confirm) return;

        if (h.listing != null) {
            if (pl.combat().blocked(p)) return;
            pl.ah().buy(p, h.listing.id);
            pl.ah().open(p, h.ahPage, null, false);
            return;
        }
        confirmShop(p, h);
    }

    private void confirmShop(Player p, Menus.BuyHolder h) {
        if (pl.combat().blocked(p)) return;
        PlayerData d = pl.data().get(p);
        Shop.Entry en = h.entry;
        long total = h.total();
        if (d.money < total) {
            p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&cSaldo insuficiente. Você tem &f" + Money.full(d.money)));
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        if (en.special() != null) {
            d.money -= total;
            Items.give(p, pl.pick().create());
            p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&aVocê comprou a &6Picareta 3x3&a! Ela some em &f"
                    + pl.getConfig().getLong("picareta.horas", 24) + "h&a."));
        } else {
            ItemStack proto = Items.build(en);
            if (h.qty > Menus.capacity(p, proto)) {
                p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&cSem espaço no inventário para essa quantidade."));
                return;
            }
            d.money -= total;
            int left = h.qty;
            while (left > 0) {
                int n = Math.min(left, proto.getMaxStackSize());
                ItemStack c = proto.clone();
                c.setAmount(n);
                Items.give(p, c);
                left -= n;
            }
            p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&aComprou &f" + h.qty + "x " + Menus.pretty(en.material().name())
                    + " &apor &f" + Money.full(total)));
        }
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
        Menus.openCategory(p, h.category);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (locked(e.getView().getTopInventory().getHolder())) e.setCancelled(true);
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
}
