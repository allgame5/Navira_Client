package eu.codeflash.naviraclient.mc.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import eu.codeflash.naviraclient.mc.Tweaks;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Navira-Logo in der Spielerliste. Minecraft berechnet daraus auch die Breite der Spalten. */
@Mixin(PlayerTabOverlay.class)
abstract class PlayerTabOverlayMixin {
	@ModifyReturnValue(method = "getNameForDisplay", at = @At("RETURN"))
	private Component navira$logo(Component name, PlayerInfo player) {
		return Tweaks.tab(player, name);
	}
}
