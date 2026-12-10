package com.smp.core;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.UUID;

public final class PlayerData {
    public final UUID id;
    public String name;
    public long money;
    public Rank rank = Rank.NORMAL;
    public long playSeconds;
    public long sellEarned;
    public long afkPoints;
    /** Quando a assinatura (VIP/PLUS/ELITE) acaba. 0 = permanente. */
    public long rankExpires;
    public final LinkedHashMap<String, String> homes = new LinkedHashMap<>();
    public final HashMap<String, Long> missions = new HashMap<>();
    /** Progresso 'zerado' de missões de kits diários. */
    public final HashMap<String, Long> missionBase = new HashMap<>();
    public final HashMap<String, Long> kitNext = new HashMap<>();

    public PlayerData(UUID id, String name) {
        this.id = id;
        this.name = name;
    }
}
