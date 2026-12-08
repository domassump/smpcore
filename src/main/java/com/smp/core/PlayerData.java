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
    public final LinkedHashMap<String, String> homes = new LinkedHashMap<>();
    public final HashMap<String, Long> missions = new HashMap<>();
    public final HashMap<String, Long> kitNext = new HashMap<>();

    public PlayerData(UUID id, String name) {
        this.id = id;
        this.name = name;
    }
}
