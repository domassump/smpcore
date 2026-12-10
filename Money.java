package com.smp.core;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Money {
    private static final NumberFormat NF = NumberFormat.getIntegerInstance(Locale.of("pt", "BR"));
    private static final Pattern P = Pattern.compile("^([\\d.,]+)(mil|mi|bi|k|m|b|t)?$");

    /** R$ 1.234.567 */
    public static String full(long v) {
        return "R$ " + NF.format(v);
    }

    /** R$ 1,5M */
    public static String shortFmt(long v) {
        String[] suf = {"", "K", "M", "B", "T"};
        double x = v;
        int i = 0;
        while (x >= 1000 && i < 4) {
            x /= 1000;
            i++;
        }
        String t;
        if (i == 0) {
            t = String.valueOf(v);
        } else {
            t = String.format(Locale.ROOT, "%.1f", x);
            if (t.endsWith(".0")) t = t.substring(0, t.length() - 2);
        }
        return "R$ " + t + suf[i];
    }

    /** "10k", "1.5m", "2,5 mi", "1.000" -> valor. Retorna -1 se inválido. */
    public static long parse(String raw) {
        if (raw == null) return -1;
        String s = raw.trim().toLowerCase(Locale.ROOT).replace("r$", "").replace("$", "").replace(" ", "");
        Matcher m = P.matcher(s);
        if (!m.matches()) return -1;
        String num = m.group(1);
        String suf = m.group(2);
        while (!num.isEmpty() && (num.endsWith(".") || num.endsWith(","))) num = num.substring(0, num.length() - 1);
        if (num.isEmpty()) return -1;
        int last = Math.max(num.lastIndexOf('.'), num.lastIndexOf(','));
        String norm;
        if (last < 0) {
            norm = num;
        } else {
            int after = num.length() - last - 1;
            if (after == 3 && suf == null) {
                norm = num.replace(".", "").replace(",", "");
            } else {
                norm = num.substring(0, last).replace(".", "").replace(",", "") + "." + num.substring(last + 1);
            }
        }
        double v;
        try {
            v = Double.parseDouble(norm);
        } catch (NumberFormatException e) {
            return -1;
        }
        if (suf != null) {
            switch (suf) {
                case "k", "mil" -> v *= 1e3;
                case "m", "mi" -> v *= 1e6;
                case "b", "bi" -> v *= 1e9;
                case "t" -> v *= 1e12;
                default -> { }
            }
        }
        if (v > 9e15) return -1;
        return (long) v;
    }

    /** 3725 -> "1h 2m" */
    public static String time(long seconds) {
        long h = seconds / 3600, m = (seconds % 3600) / 60, s = seconds % 60;
        if (h > 0) return h + "h " + m + "m";
        if (m > 0) return m + "m " + s + "s";
        return s + "s";
    }

    /** 90000 -> "1d 1h" | 3725 -> "1h 2m" */
    public static String timeLong(long seconds) {
        long d = seconds / 86400, h = (seconds % 86400) / 3600, m = (seconds % 3600) / 60;
        if (d > 0) return d + "d " + h + "h";
        if (h > 0) return h + "h " + m + "m";
        if (m > 0) return m + "m";
        return Math.max(0, seconds) + "s";
    }

    private Money() {}
}
