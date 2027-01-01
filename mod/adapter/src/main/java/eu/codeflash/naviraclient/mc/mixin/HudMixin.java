package eu.codeflash.naviraclient.mc.mixin;

import eu.codeflash.naviraclient.Hooks;
import net.minecraft.client.Minecraft;
//#if MC >= 260200
import net.minecraft.client.gui.Hud;
//#else
import net.minecraft.client.gui.Gui;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lässt Fadenkreuz und Effekt-Symbole von Minecraft weg, solange die eigenen gezeichnet werden. */
//#if MC >= 260200
@Mixin(Hud.class)
//#else
@Mixin(Gui.class)
//#endif
abstract class HudMixin {
	@Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
	private void navira$scoreboard(CallbackInfo ci) {
		if (Hooks.hideScoreboard) {
			ci.cancel();
		}
	}

	//#if MC >= 12106
	//#if MC >= 260000
	@Inject(method = "extractBossOverlay", at = @At("HEAD"), cancellable = true)
	//#else
	@Inject(method = "renderBossOverlay", at = @At("HEAD"), cancellable = true)
	//#endif
	private void navira$boss(CallbackInfo ci) {
		if (Hooks.hideBossBar) {
			ci.cancel();
		}
	}
	//#endif

	//#if MC >= 260000
	@Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
	//#else
	@Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
	//#endif
	private void navira$crosshair(CallbackInfo ci) {
		if (Hooks.crosshair && Minecraft.getInstance().options.getCameraType().isFirstPerson() && Minecraft.getInstance().player != null && !Minecraft.getInstance().player.isSpectator()) {
			ci.cancel();
		}
	}

	//#if MC >= 260000
	@Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
	//#else
	@Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
	//#endif
	private void navira$effects(CallbackInfo ci) {
		if (Hooks.hideEffects) {
			ci.cancel();
		}
	}
}
