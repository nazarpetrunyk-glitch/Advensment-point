package com.example.achievementpoints;

import java.util.Optional;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

public class AchievementPointsMod implements ModInitializer {
	public static final String OBJECTIVE_NAME = "achievement_points";

	private static MinecraftServer server;

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			server = s;
			getOrCreateObjective(s);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);

		// Show "0" for players who have no points yet.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> {
			Objective objective = getOrCreateObjective(s);
			ScoreAccess score = s.getScoreboard().getOrCreatePlayerScore(handler.getPlayer(), objective);
			score.set(score.get());
		});
	}

	private static Objective getOrCreateObjective(MinecraftServer s) {
		Scoreboard scoreboard = s.getScoreboard();
		Objective objective = scoreboard.getObjective(OBJECTIVE_NAME);
		if (objective == null) {
			objective = scoreboard.addObjective(
					OBJECTIVE_NAME,
					ObjectiveCriteria.DUMMY,
					Component.literal("Points"),
					ObjectiveCriteria.RenderType.INTEGER,
					true,
					null);
		}
		// LIST slot = the Tab menu, number is shown between the nickname and the ping bar
		scoreboard.setDisplayObjective(DisplaySlot.LIST, objective);
		return objective;
	}

	/** Called by the mixin when a player has just fully completed an advancement. */
	public static void onAdvancementCompleted(ServerPlayer player, AdvancementHolder holder) {
		if (server == null) {
			return;
		}
		Advancement advancement = holder.value();

		// Root tabs (Minecraft, Nether, ...) are given automatically - skip them.
		if (advancement.parent().isEmpty()) {
			return;
		}
		// Hidden/recipe advancements have no display - skip them.
		Optional<DisplayInfo> display = advancement.display();
		if (display.isEmpty()) {
			return;
		}

		int points = switch (display.get().getType()) {
			case TASK -> 1;
			case GOAL -> 5;
			case CHALLENGE -> 10;
		};

		Objective objective = getOrCreateObjective(server);
		server.getScoreboard().getOrCreatePlayerScore(player, objective).add(points);
	}
}
