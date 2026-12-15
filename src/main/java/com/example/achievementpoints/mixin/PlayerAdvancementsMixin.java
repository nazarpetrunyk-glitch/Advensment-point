package com.example.achievementpoints.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.example.achievementpoints.AchievementPointsMod;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;

@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsMixin {
	@Shadow
	private ServerPlayer player;

	@Shadow
	public abstract AdvancementProgress getOrStartProgress(AdvancementHolder holder);

	@Unique
	private boolean achievementPoints$wasDone;

	@Inject(method = "award", at = @At("HEAD"))
	private void achievementPoints$before(AdvancementHolder holder, String criterion, CallbackInfoReturnable<Boolean> cir) {
		this.achievementPoints$wasDone = this.getOrStartProgress(holder).isDone();
	}

	@Inject(method = "award", at = @At("RETURN"))
	private void achievementPoints$after(AdvancementHolder holder, String criterion, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue() && !this.achievementPoints$wasDone && this.getOrStartProgress(holder).isDone()) {
			AchievementPointsMod.onAdvancementCompleted(this.player, holder);
		}
	}
}
