package de.tagesprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.OptionalDouble;

public final class ProfitScreen extends Screen {
    private static final int WHITE = 0xFFFFFFFF, GRAY = 0xFFAAAAAA, GREEN = 0xFF55FF55, RED = 0xFFFF5555, GOLD = 0xFFFFAA00;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM. HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private int tab;
    private int scroll;
    private EditBox goalBox;
    private String goalText;

    public ProfitScreen() {
        super(Component.literal("Tagesprofit"));
    }

    private int left() { return width / 2 - 150; }
    private int top() { return height / 2 - 112; }

    @Override
    protected void init() {
        String[] tabs = {"Heute", "Verlauf", "Tage"};
        for (int i = 0; i < tabs.length; i++) {
            int index = i;
            addRenderableWidget(Button.builder(Component.literal(tabs[i]), b -> { tab = index; scroll = 0; rebuildWidgets(); })
                    .bounds(left() + i * 102, top() + 14, 96, 20).build());
        }
        goalBox = null;
        if (tab != 0) return;
        goalBox = new EditBox(font, left(), top() + 52, 190, 20, Component.literal("Tagesziel"));
        goalBox.setMaxLength(20);
        if (goalText == null) goalText = TagesProfit.data.goal > 0 ? String.format("%.0f", TagesProfit.data.goal) : "";
        goalBox.setValue(goalText);
        goalBox.setResponder(s -> goalText = s);
        addRenderableWidget(goalBox);
        addRenderableWidget(Button.builder(Component.literal("Ziel speichern"), b -> saveGoal())
                .bounds(left() + 196, top() + 52, 104, 20).build());
    }

    private void saveGoal() {
        OptionalDouble v = Money.parse(goalBox.getValue());
        if (v.isEmpty() || v.getAsDouble() < 0) return;
        TagesProfit.data.goal = v.getAsDouble();
        TagesProfit.data.reachedOn = "";
        TagesProfit.notifyGoal(Minecraft.getInstance());
        TagesProfit.data.save(TagesProfit.FILE);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll = Math.max(0, scroll - (int) Math.signum(dy) * 3);
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(left() - 10, top() - 8, left() + 310, top() + 230, 0xE0101018);
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, "Tagesprofit – HugoSMP", width / 2, top(), GOLD);
        if (tab == 0) today(g);
        else if (tab == 1) history(g);
        else days(g);
    }

    private void today(GuiGraphicsExtractor g) {
        Data data = TagesProfit.data;
        Data.Sum s = data.today();
        int x = left(), y = top();
        g.text(font, "Tagesziel (z. B. 500000, 500k, 2m)", x, y + 41, GRAY, false);
        row(g, "Verdient heute", Money.format(s.in), GREEN, y + 82);
        row(g, "Ausgegeben heute", Money.format(s.out), RED, y + 96);
        row(g, "Profit heute", Money.format(s.profit()), s.profit() >= 0 ? GREEN : RED, y + 110);
        row(g, "Tagesdurchschnitt (Profit)", Money.format(data.average()), WHITE, y + 124);
        row(g, "Kontostand", TagesProfit.balance.isPresent()
                ? Money.format(TagesProfit.balance.getAsDouble()) : "noch nicht erkannt", WHITE, y + 138);
        if (data.goal <= 0) return;
        double part = Math.max(0, Math.min(1, s.profit() / data.goal));
        g.fill(x, y + 160, x + 300, y + 172, 0xFF333344);
        g.fill(x, y + 160, x + (int) (300 * part), y + 172, part >= 1 ? GREEN : GOLD);
        g.centeredText(font, part >= 1 ? "Tagesziel erreicht!"
                : (int) (part * 100) + " % – noch " + Money.format(data.goal - s.profit()), width / 2, y + 180, WHITE);
    }

    private void history(GuiGraphicsExtractor g) {
        List<Data.Entry> list = TagesProfit.data.entries;
        if (list.isEmpty()) { empty(g); return; }
        scroll = Math.min(scroll, list.size() - 1);
        for (int i = 0; i < 15 && scroll + i < list.size(); i++) {
            Data.Entry e = list.get(list.size() - 1 - scroll - i);
            row(g, TIME.format(Instant.ofEpochMilli(e.time)), (e.amount > 0 ? "+" : "") + Money.format(e.amount),
                    e.amount > 0 ? GREEN : RED, top() + 44 + i * 12);
        }
    }

    private void days(GuiGraphicsExtractor g) {
        var days = TagesProfit.data.days().descendingMap();
        if (days.isEmpty()) { empty(g); return; }
        scroll = Math.min(scroll, days.size() - 1);
        int y = top() + 44;
        for (var day : days.entrySet().stream().skip(scroll).limit(7).toList()) {
            Data.Sum s = day.getValue();
            row(g, DAY.format(day.getKey()), "Profit " + Money.format(s.profit()), s.profit() >= 0 ? GREEN : RED, y);
            g.text(font, "Verdient " + Money.format(s.in) + "  |  Ausgegeben " + Money.format(s.out), left() + 6, y + 11, GRAY, false);
            y += 26;
        }
    }

    private void empty(GuiGraphicsExtractor g) {
        g.centeredText(font, "Noch keine Daten.", width / 2, top() + 80, GRAY);
    }

    private void row(GuiGraphicsExtractor g, String label, String value, int color, int y) {
        g.text(font, label, left(), y, GRAY, false);
        g.text(font, value, left() + 300 - font.width(value), y, color, false);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
