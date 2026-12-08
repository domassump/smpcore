package com.smp.core;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/** Converte textos com &cores em Component. */
public final class Txt {
    private static final LegacyComponentSerializer L = LegacyComponentSerializer.legacyAmpersand();

    public static Component c(String s) {
        return L.deserialize(s);
    }

    /** Para nome/lore de item (sem itálico). */
    public static Component item(String s) {
        return L.deserialize(s).decoration(TextDecoration.ITALIC, false);
    }

    private Txt() {}
}
