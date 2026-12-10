package com.smp.core;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class SMPPlugin extends JavaPlugin {
    public static final String PREFIX = "&8[&6SMP&8] ";
    public static final int CONFIG_VERSION = 4;
    private static SMPPlugin inst;

    private DataStore data;
    private final Missions missions = new Missions();
    private final KitManager kits = new KitManager();
    private final Shop shop = new Shop();
    private final Sell sell = new Sell();
    private BoardManager board;
    private PickaxeManager pick;
    private Ah ah;
    private Rtp rtp;
    private Lobby lobby;
    private Vip vip;
    private Combat combat;
    private Afk afk;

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
    public Ah ah() { return ah; }
    public Rtp rtp() { return rtp; }
    public Lobby lobby() { return lobby; }
    public Vip vip() { return vip; }
    public Combat combat() { return combat; }
    public Afk afk() { return afk; }

    @Override
    public void onEnable() {
        inst = this;
        migrateConfig();
        saveDefaultConfig();
        data = new DataStore(this);
        data.load();
        reloadAll();
        pick = new PickaxeManager(this);
        board = new BoardManager(this);
        ah = new Ah(this);
        ah.load();
        rtp = new Rtp(this);
        lobby = new Lobby(this);
        vip = new Vip(this);
        combat = new Combat(this);
        afk = new Afk(this);

        Bukkit.getPluginManager().registerEvents(new GameListener(this), this);
        Bukkit.getPluginManager().registerEvents(new MenuListener(this), this);
        Bukkit.getPluginManager().registerEvents(pick, this);
        Bukkit.getPluginManager().registerEvents(lobby, this);
        Bukkit.getPluginManager().registerEvents(combat, this);

        Commands c = new Commands(this);
        for (String n : new String[]{"money", "pay", "eco", "rank", "sethome", "home", "delhome", "homes",
                "shop", "sell", "kit", "smp", "spawn", "pvp", "rtp", "ah", "vender", "perfil", "afk", "vip"}) {
            PluginCommand pc = getCommand(n);
            if (pc != null) {
                pc.setExecutor(c);
                pc.setTabCompleter(c);
            }
        }

        // lobby (cria o mundo vazio e constrói na primeira vez)
        Bukkit.getScheduler().runTask(this, () -> lobby.setup());

        // a cada segundo: tempo de jogo + painel + nomes
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) data.get(p).playSeconds++;
            board.tick();
            combat.tick();
            afk.tick();
        }, 20L, 20L);
        // assinaturas vencidas (VIP/PLUS/ELITE)
        Bukkit.getScheduler().runTaskTimer(this, () -> vip.tick(), 600L, 600L);
        // picaretas vencidas
        Bukkit.getScheduler().runTaskTimer(this, () -> pick.scan(), 100L, 200L);
        // leilão: anúncios vencidos
        Bukkit.getScheduler().runTaskTimer(this, () -> ah.scan(), 1200L, 1200L);
        // salva a cada 5 minutos
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            data.save();
            ah.save();
        }, 6000L, 6000L);

        for (Player p : Bukkit.getOnlinePlayers()) board.join(p);
        getLogger().info("SMPCore ligado!");
    }

    /** Se a config for de uma versão antiga, guarda como config_antigo.yml e gera a nova. */
    private void migrateConfig() {
        File cf = new File(getDataFolder(), "config.yml");
        if (!cf.exists()) return;
        YamlConfiguration old = YamlConfiguration.loadConfiguration(cf);
        if (old.getInt("config-versao", 1) >= CONFIG_VERSION) return;
        File bak = new File(getDataFolder(), "config_antigo.yml");
        if (bak.exists()) bak.delete();
        if (cf.renameTo(bak)) getLogger().info("Config antiga salva em config_antigo.yml; criando a nova (versao " + CONFIG_VERSION + ").");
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
        if (ah != null) ah.save();
    }
}
