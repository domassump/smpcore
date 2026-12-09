package com.smp.core;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.RayTraceResult;

import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.List;

/** Picareta que quebra 3x3 e se autodestrói depois de X horas. */
public final class PickaxeManager implements Listener {
    private final SMPPlugin pl;
    private final NamespacedKey kPick;
    private final NamespacedKey kExp;

    public PickaxeManager(SMPPlugin pl) {
        this.pl = pl;
        this.kPick = new NamespacedKey(pl, "pick3x3");
        this.kExp = new NamespacedKey(pl, "expira");
    }

    public ItemStack create() {
        long hours = pl.getConfig().getLong("picareta.horas", 24);
        long exp = System.currentTimeMillis() + hours * 3600_000L;
        ItemStack it = new ItemStack(Material.NETHERITE_PICKAXE);
        ItemMeta m = it.getItemMeta();
        m.displayName(Txt.item("&6&lPicareta 3x3"));
        m.setUnbreakable(true);
        m.getPersistentDataContainer().set(kPick, PersistentDataType.BYTE, (byte) 1);
        m.getPersistentDataContainer().set(kExp, PersistentDataType.LONG, exp);
        it.setItemMeta(m);
        it.addUnsafeEnchantment(Enchantment.EFFICIENCY, 5);
        it.addUnsafeEnchantment(Enchantment.FORTUNE, 3);
        refreshLore(it);
        return it;
    }

    public boolean isPick(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return false;
        return it.getItemMeta().getPersistentDataContainer().has(kPick, PersistentDataType.BYTE);
    }

    public long expiry(ItemStack it) {
        if (!isPick(it)) return 0;
        Long v = it.getItemMeta().getPersistentDataContainer().get(kExp, PersistentDataType.LONG);
        return v == null ? 0 : v;
    }

    private void refreshLore(ItemStack it) {
        ItemMeta m = it.getItemMeta();
        Long exp = m.getPersistentDataContainer().get(kExp, PersistentDataType.LONG);
        long left = exp == null ? 0 : Math.max(0, (exp - System.currentTimeMillis()) / 1000);
        List<Component> lore = new ArrayList<>();
        lore.add(Txt.item("&7Quebra blocos em área &f3x3"));
        lore.add(Txt.item("&7Eficiência V · Fortuna III · Inquebrável"));
        lore.add(Txt.item(""));
        lore.add(Txt.item("&cSe autodestrói em: &f" + Money.time(left)));
        m.lore(lore);
        it.setItemMeta(m);
    }

    /** Roda de tempos em tempos: remove picaretas vencidas e atualiza o tempo restante. */
    public void scan() {
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            scanInv(p, p.getInventory(), now);
            scanInv(p, p.getEnderChest(), now);
        }
    }

    private void scanInv(Player p, Inventory inv, long now) {
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            if (!isPick(it)) continue;
            if (now >= expiry(it)) {
                inv.setItem(i, null);
                destroyed(p);
            } else {
                refreshLore(it);
            }
        }
    }

    private void destroyed(Player p) {
        p.sendMessage(Txt.c(SMPPlugin.PREFIX + "&cSua &6Picareta 3x3&c se autodestruiu!"));
        p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_BREAK, 1f, 1f);
        p.getWorld().spawnParticle(Particle.SMOKE, p.getLocation().add(0, 1, 0), 20, 0.3, 0.3, 0.3, 0.02);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        ItemStack tool = p.getInventory().getItemInMainHand();
        if (!isPick(tool)) return;

        if (System.currentTimeMillis() >= expiry(tool)) {
            e.setCancelled(true);
            p.getInventory().setItemInMainHand(null);
            destroyed(p);
            return;
        }

        RayTraceResult r = p.rayTraceBlocks(8);
        BlockFace face = (r != null && r.getHitBlockFace() != null) ? r.getHitBlockFace() : BlockFace.UP;
        Block center = e.getBlock();
        PlayerData d = pl.data().get(p);

        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) continue;
                int dx = 0, dy = 0, dz = 0;
                if (face.getModX() != 0) {
                    dy = a;
                    dz = b;
                } else if (face.getModY() != 0) {
                    dx = a;
                    dz = b;
                } else {
                    dx = a;
                    dy = b;
                }
                Block n = center.getRelative(dx, dy, dz);
                if (!canBreak(n, tool)) continue;
                pl.missions().add(d, "BREAK", n.getType().name(), 1);
                n.breakNaturally(tool);
            }
        }
    }

    private boolean canBreak(Block b, ItemStack tool) {
        Material t = b.getType();
        if (t.isAir() || b.isLiquid()) return false;
        if (t.getHardness() < 0) return false;
        return b.isPreferredTool(tool);
    }
}
