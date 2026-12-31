package de.tagesprofit;

import java.util.Locale;
import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Liest und formatiert Geldbetraege wie 329.307, 100,000 oder 1.5M. */
public final class Money {
    public static OptionalDouble parse(String raw) {
        String s = raw.trim().replace("$", "").replace(" ", "").toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return OptionalDouble.empty();
        double factor = switch (s.charAt(s.length() - 1)) {
            case 'k' -> 1e3;
            case 'm' -> 1e6;
            case 'b' -> 1e9;
            case 't' -> 1e12;
            default -> 1;
        };
        if (factor != 1) s = s.substring(0, s.length() - 1);
        s = s.replaceAll("[.,]+$", "");
        if (factor == 1 && s.matches("\\d{1,3}(\\.\\d{3})+|\\d{1,3}(,\\d{3})+")) {
            s = s.replace(".", "").replace(",", "");
        } else if (s.lastIndexOf(',') > s.lastIndexOf('.')) {
            s = s.replace(".", "").replace(',', '.');
        } else {
            s = s.replace(",", "");
        }
        try {
            return OptionalDouble.of(Double.parseDouble(s) * factor);
        } catch (NumberFormatException e) {
            return OptionalDouble.empty();
        }
    }

    public static OptionalDouble find(Pattern pattern, String line) {
        Matcher m = pattern.matcher(line);
        return m.find() ? parse(m.group(1)) : OptionalDouble.empty();
    }

    public static String format(double v) {
        return String.format(Locale.GERMANY, "%,.0f $", v);
    }
}
