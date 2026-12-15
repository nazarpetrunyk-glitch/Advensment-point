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

		// On join, count ALL advancements the player has already completed.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> {
			ServerPlayer player = handler.getPlayer();
			Objective objective = getOrCreateObjective(s);
			int total = 0;
			for (AdvancementHolder holder : s.getAdvancements().getAllAdvancements()) {
				if (player.getAdvancements().getOrStartProgress(holder).isDone()) {
					total += pointsFor(holder);
				}
			}
			s.getScoreboard().getOrCreatePlayerScore(player, objective).set(total);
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
		scoreboard.setDisplayObjective(DisplaySlot.LIST, objective);
		return objective;
	}

	private static int pointsFor(AdvancementHolder holder) {
		Advancement advancement = holder.value();
		// Root tabs are given automatically - they don't count.
		if (advancement.parent().isEmpty()) {
			return 0;
		}
		Optional<DisplayInfo> display = advancement.display();
		if (display.isEmpty()) {
			return 0;
		}
		return switch (display.get().type()) {
			case TASK -> 1;
			case GOAL -> 5;
			case CHALLENGE -> 10;
		};
	}

	/** Called by the mixin when a player has just fully completed an advancement. */
	public static void onAdvancementCompleted(ServerPlayer player, AdvancementHolder holder) {
		if (server == null) {
			return;
		}
		int points = pointsFor(holder);
		if (points > 0) {
			Objective objective = getOrCreateObjective(server);
			server.getScoreboard().getOrCreatePlayerScore(player, objective).add(points);
		}
	}
}
