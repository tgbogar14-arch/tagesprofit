package de.tagesprofit;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.nio.file.Path;
import java.util.Locale;
import java.util.OptionalDouble;
import java.util.regex.Pattern;

public final class TagesProfit implements ClientModInitializer {
    static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("tagesprofit.json");
    static Data data;
    /** Zuletzt gesehener Kontostand; leer = noch keiner gelesen. */
    static OptionalDouble balance = OptionalDouble.empty();
    private static int ticks;
    private static int wait = 100;

    @Override
    public void onInitializeClient() {
        data = Data.load(FILE);
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("tagesprofit", "main"));
        KeyMapping open = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.tagesprofit.open", InputConstants.KEY_J, category));

        // Nach jedem Serverwechsel neu anfangen, damit nichts falsch gezaehlt wird.
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
            balance = OptionalDouble.empty();
            wait = 100;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.consumeClick()) mc.gui.setScreen(new ProfitScreen());
            if (wait > 0) { wait--; return; }
            if (++ticks % 10 == 0 && onHugo(mc)) check(mc);
        });
    }

    private static boolean onHugo(Minecraft mc) {
        ServerData server = mc.getCurrentServer();
        if (server == null || mc.level == null) return false;
        String host = server.ip.toLowerCase(Locale.ROOT).split(":")[0];
        return host.equals("hugosmp.net") || host.endsWith(".hugosmp.net");
    }

    private static OptionalDouble readBalance(Minecraft mc) {
        Scoreboard board = mc.level.getScoreboard();
        Objective objective = board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective == null) return OptionalDouble.empty();
        Pattern pattern = Pattern.compile(data.balancePattern);
        for (PlayerScoreEntry entry : board.listPlayerScores(objective)) {
            PlayerTeam team = board.getPlayersTeam(entry.owner());
            String line = PlayerTeam.formatNameForTeam(team, entry.ownerName()).getString().replaceAll("§.", "");
            OptionalDouble v = Money.find(pattern, line);
            if (v.isPresent()) return v;
        }
        return OptionalDouble.empty();
    }

    private static void check(Minecraft mc) {
        OptionalDouble now = readBalance(mc);
        if (now.isEmpty()) return;
        if (balance.isPresent()) {
            double diff = now.getAsDouble() - balance.getAsDouble();
            if (Math.abs(diff) >= 0.01) {
                data.entries.add(new Data.Entry(System.currentTimeMillis(), diff));
                notifyGoal(mc);
                data.save(FILE);
            }
        }
        balance = now;
    }

    static void notifyGoal(Minecraft mc) {
        if (mc.player == null || !data.goalJustReached()) return;
        mc.player.sendSystemMessage(Component.literal("★ Tagesziel erreicht! Profit heute: "
                + Money.format(data.today().profit()) + " (Ziel: " + Money.format(data.goal) + ")")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        mc.player.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f, 1.0f);
    }
}
