package eu.codeflash.naviraclient.mc.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import eu.codeflash.naviraclient.Hooks;
import eu.codeflash.naviraclient.mc.Tweaks;
//#if MC >= 260000
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#else
import net.minecraft.client.gui.GuiGraphics;
//#endif
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Navira-Logo und Ping als Zahl in der Spielerliste. Minecraft berechnet daraus auch die Breite der Spalten. */
@Mixin(PlayerTabOverlay.class)
abstract class PlayerTabOverlayMixin {
	//#if MC >= 260000
	@Inject(method = "extractPingIcon", at = @At("HEAD"), cancellable = true)
	private void navira$ping(GuiGraphicsExtractor graphics, int width, int x, int y, PlayerInfo player, CallbackInfo ci) {
	//#else
	@Inject(method = "renderPingIcon", at = @At("HEAD"), cancellable = true)
	private void navira$ping(GuiGraphics graphics, int width, int x, int y, PlayerInfo player, CallbackInfo ci) {
	//#endif
		if (Hooks.tabPing) {
			Tweaks.ping(graphics, x + width - 1, y, player.getLatency());
			ci.cancel();
		}
	}

	@ModifyReturnValue(method = "getNameForDisplay", at = @At("RETURN"))
	private Component navira$logo(Component name, PlayerInfo player) {
		return Tweaks.tab(player, name);
	}
}
