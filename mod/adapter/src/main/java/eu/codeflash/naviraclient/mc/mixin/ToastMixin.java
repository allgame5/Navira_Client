package eu.codeflash.naviraclient.mc.mixin;

import eu.codeflash.naviraclient.Hooks;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.Toast;
//#if MC >= 12102
import net.minecraft.client.gui.components.toasts.ToastManager;
//#else
import net.minecraft.client.gui.components.toasts.ToastComponent;
//#endif
import net.minecraft.client.gui.components.toasts.TutorialToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nur die Fenster, die im Alltag stören. Fehlermeldungen von Minecraft und Hinweise anderer Mods bleiben. */
//#if MC >= 12102
@Mixin(ToastManager.class)
//#else
@Mixin(ToastComponent.class)
//#endif
abstract class ToastMixin {
	@Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
	private void navira$quiet(Toast toast, CallbackInfo ci) {
		if (Hooks.noToasts && (toast instanceof RecipeToast || toast instanceof AdvancementToast || toast instanceof TutorialToast)) {
			ci.cancel();
		}
	}
}
