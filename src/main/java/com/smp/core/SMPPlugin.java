package com.smp.core;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class SMPPlugin extends JavaPlugin {
    public static final String PREFIX = "&8[&6SMP&8] ";
    private static SMPPlugin inst;

    private DataStore data;
    private final Missions missions = new Missions();
    private final KitManager kits = new KitManager();
    private final Shop shop = new Shop();
    private final Sell sell = new Sell();
    private BoardManager board;
    private PickaxeManager pick;

    public static SMPPlugin get() {
        return inst;
    }

    public DataStore data() { return data; }
    public Missions missions() { return missions; }
    public KitManager kits() { return kits; }
    public Shop shop() { return shop; }
    public Sell sell() { return sell; }
    public BoardManager board() { return board; }
    public PickaxeManager pick() { return pick; }

    @Override
    public void onEnable() {
        inst = this;
        saveDefaultConfig();
        data = new DataStore(this);
        data.load();
        reloadAll();
        pick = new PickaxeManager(this);
        board = new BoardManager(this);

        Bukkit.getPluginManager().registerEvents(new GameListener(this), this);
        Bukkit.getPluginManager().registerEvents(new MenuListener(this), this);
        Bukkit.getPluginManager().registerEvents(pick, this);

        Commands c = new Commands(this);
        for (String n : new String[]{"money", "pay", "eco", "rank", "sethome", "home", "delhome", "homes",
                "shop", "sell", "kit", "smp"}) {
            PluginCommand pc = getCommand(n);
            if (pc != null) {
                pc.setExecutor(c);
                pc.setTabCompleter(c);
            }
        }

        // a cada segundo: tempo de jogo + painel + nomes
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) data.get(p).playSeconds++;
            board.tick();
        }, 20L, 20L);
        // picaretas vencidas
        Bukkit.getScheduler().runTaskTimer(this, () -> pick.scan(), 100L, 200L);
        // salva a cada 5 minutos
        Bukkit.getScheduler().runTaskTimer(this, () -> data.save(), 6000L, 6000L);

        for (Player p : Bukkit.getOnlinePlayers()) board.join(p);
        getLogger().info("SMPCore ligado!");
    }

    public void reloadAll() {
        reloadConfig();
        missions.load(getConfig());
        kits.load(getConfig());
        shop.load(getConfig());
        sell.load(getConfig());
    }

    @Override
    public void onDisable() {
        if (data != null) data.save();
    }
}
