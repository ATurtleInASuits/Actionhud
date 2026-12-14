package com.auctionhud;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses "90", "5m", "1h30m", "2:30", "1:00:00" into seconds, and formats seconds as m:ss. */
public final class Durations {
    private Durations() {}

    public static final long MAX_SECONDS = 7L * 24 * 3600;
    private static final Pattern UNITS = Pattern.compile("^(?:(\\d+)h)?(?:(\\d+)m)?(?:(\\d+)s)?$");

    /** @return seconds (&gt; 0), or -1 if invalid. */
    public static long parseSeconds(String raw) {
        if (raw == null) return -1;
        String s = raw.trim().toLowerCase(Locale.ROOT).replace(" ", "");
        if (s.isEmpty()) return -1;
        long out;
        try {
            if (s.matches("\\d+")) {
                out = Long.parseLong(s);
            } else if (s.matches("\\d+:\\d{1,2}(:\\d{1,2})?")) {
                String[] p = s.split(":");
                if (p.length == 2) out = Long.parseLong(p[0]) * 60 + Long.parseLong(p[1]);
                else out = Long.parseLong(p[0]) * 3600 + Long.parseLong(p[1]) * 60 + Long.parseLong(p[2]);
            } else {
                Matcher m = UNITS.matcher(s);
                if (!m.matches() || (m.group(1) == null && m.group(2) == null && m.group(3) == null)) return -1;
                long h = m.group(1) == null ? 0 : Long.parseLong(m.group(1));
                long mi = m.group(2) == null ? 0 : Long.parseLong(m.group(2));
                long se = m.group(3) == null ? 0 : Long.parseLong(m.group(3));
                out = h * 3600 + mi * 60 + se;
            }
        } catch (NumberFormatException e) {
            return -1;
        }
        if (out <= 0 || out > MAX_SECONDS) return -1;
        return out;
    }

    public static String format(long seconds) {
        if (seconds < 0) seconds = 0;
        long h = seconds / 3600, m = (seconds % 3600) / 60, s = seconds % 60;
        if (h > 0) return String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s);
        return String.format(Locale.ROOT, "%02d:%02d", m, s);
    }
}
