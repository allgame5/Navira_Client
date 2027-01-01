package eu.codeflash.naviraclient.mc.mixin;

import eu.codeflash.naviraclient.Hooks;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bossleiste ausblenden bis 1.21.5. Danach geschieht das in {@link HudMixin}. */
@Mixin(BossHealthOverlay.class)
abstract class BossHealthOverlayMixin {
	//#if MC < 12106
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void navira$boss(CallbackInfo ci) {
		if (Hooks.hideBossBar) {
			ci.cancel();
		}
	}
	//#endif
}
