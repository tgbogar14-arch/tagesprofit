package de.tagesprofit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** Gespeicherte Daten: Tagesziel und alle Geldbewegungen. */
public final class Data {
    public static final class Entry {
        long time;
        double amount;
        Entry(long time, double amount) { this.time = time; this.amount = amount; }
        LocalDate day() { return Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate(); }
    }

    public static final class Sum {
        double in, out;
        double profit() { return in - out; }
        void add(double amount) { if (amount > 0) in += amount; else out -= amount; }
    }

    double goal = 0;
    String reachedOn = "";
    /** Falls HugoSMP die Seitenleiste aendert, hier anpassen (Gruppe 1 = Betrag). */
    String balancePattern = "(?i)(?:geld|money|kontostand|guthaben|balance|\\$)\\D*?([\\d.,]+\\s?[kmbt]?)(?![a-z])";
    List<Entry> entries = new ArrayList<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    static Data load(Path file) {
        if (!Files.exists(file)) return new Data();
        try {
            Data d = GSON.fromJson(Files.readString(file), Data.class);
            return d != null ? d : new Data();
        } catch (IOException | RuntimeException e) {
            // Kaputte Datei aufheben statt ueberschreiben.
            try { Files.move(file, file.resolveSibling("tagesprofit.kaputt.json"), StandardCopyOption.REPLACE_EXISTING); }
            catch (IOException ignored) { }
            return new Data();
        }
    }

    void save(Path file) {
        try {
            Files.writeString(file, GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[Tagesprofit] Speichern fehlgeschlagen: " + e);
        }
    }

    TreeMap<LocalDate, Sum> days() {
        TreeMap<LocalDate, Sum> map = new TreeMap<>();
        for (Entry e : entries) map.computeIfAbsent(e.day(), k -> new Sum()).add(e.amount);
        return map;
    }

    Sum today() {
        return days().getOrDefault(LocalDate.now(), new Sum());
    }

    /** Durchschnittlicher Profit je Tag, an dem sich Geld bewegt hat. */
    double average() {
        return days().values().stream().mapToDouble(Sum::profit).average().orElse(0);
    }

    /** true genau einmal pro Tag, sobald das Ziel erreicht ist. */
    boolean goalJustReached() {
        String day = LocalDate.now().toString();
        if (goal <= 0 || day.equals(reachedOn) || today().profit() < goal) return false;
        reachedOn = day;
        return true;
    }
}
