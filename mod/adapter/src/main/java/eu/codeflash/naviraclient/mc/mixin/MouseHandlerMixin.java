package eu.codeflash.naviraclient.mc.mixin;

import eu.codeflash.naviraclient.Client;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Beim Zoomen ändert das Mausrad die Vergrößerung statt der Hotbar. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void navira$scroll(long window, double horizontal, double vertical, CallbackInfo ci) {
		if (Client.scroll(vertical)) {
			ci.cancel();
		}
	}
}
