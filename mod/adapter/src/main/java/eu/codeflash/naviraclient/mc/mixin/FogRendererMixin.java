package eu.codeflash.naviraclient.mc.mixin;

import eu.codeflash.naviraclient.Hooks;
import eu.codeflash.naviraclient.mc.Tweaks;
//#if MC < 12102
import com.mojang.blaze3d.systems.RenderSystem;
//#endif
import net.minecraft.client.Camera;
//#if MC < 12106
import net.minecraft.client.renderer.FogRenderer;
//#else
import net.minecraft.client.renderer.fog.FogRenderer;
//#endif
//#if MC >= 12102 && MC < 12106
import net.minecraft.client.renderer.FogParameters;
//#endif
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Entfernung und Farbe des Nebels. */
@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
	//#if MC < 12102
	@Shadow
	private static float fogRed;
	@Shadow
	private static float fogGreen;
	@Shadow
	private static float fogBlue;

	@Inject(method = "setupFog", at = @At("RETURN"))
	private static void navira$distance(Camera camera, FogRenderer.FogMode mode, float far, boolean thick, float delta, CallbackInfo ci) {
		if (mode == FogRenderer.FogMode.FOG_TERRAIN && Tweaks.fogChanged()) {
			RenderSystem.setShaderFogStart(Hooks.fogStart(RenderSystem.getShaderFogStart()));
			RenderSystem.setShaderFogEnd(Hooks.fogEnd(RenderSystem.getShaderFogEnd()));
		}
	}

	@Inject(method = "setupColor", at = @At("RETURN"))
	private static void navira$color(CallbackInfo ci) {
		if (Hooks.fogColor != 0 && Tweaks.fogChanged()) {
			fogRed = (Hooks.fogColor >> 16 & 255) / 255F;
			fogGreen = (Hooks.fogColor >> 8 & 255) / 255F;
			fogBlue = (Hooks.fogColor & 255) / 255F;
			RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0F);
		}
	}
	//#elif MC < 12106
	@Inject(method = "setupFog", at = @At("RETURN"), cancellable = true)
	private static void navira$distance(Camera camera, FogRenderer.FogMode mode, Vector4f color, float far, boolean thick, float delta, CallbackInfoReturnable<FogParameters> cir) {
		if (mode == FogRenderer.FogMode.FOG_TERRAIN && Tweaks.fogChanged()) {
			FogParameters fog = cir.getReturnValue();
			cir.setReturnValue(new FogParameters(Hooks.fogStart(fog.start()), Hooks.fogEnd(fog.end()), fog.shape(), fog.red(), fog.green(), fog.blue(), fog.alpha()));
		}
	}

	@Inject(method = "computeFogColor", at = @At("RETURN"))
	private static void navira$color(CallbackInfoReturnable<Vector4f> cir) {
		navira$paint(cir.getReturnValue());
	}
	//#elif MC < 260000
	@Inject(method = "computeFogColor", at = @At("RETURN"))
	private void navira$color(CallbackInfoReturnable<Vector4f> cir) {
		navira$paint(cir.getReturnValue());
	}
	//#else
	@Inject(method = "computeFogColor", at = @At("RETURN"))
	private void navira$color(Camera camera, float delta, net.minecraft.client.multiplayer.ClientLevel level, int distance, float darkness, Vector4f result, CallbackInfo ci) {
		navira$paint(result);
	}
	//#endif

	//#if MC >= 12106
	// Reihenfolge der Zahlen: Umgebung Anfang und Ende, Sichtweite Anfang und Ende, Himmel, Wolken.
	@ModifyVariable(method = "updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("HEAD"), ordinal = 0, argsOnly = true)
	private float navira$environmentStart(float value) {
		return Tweaks.fogChanged() ? Hooks.fogStart(value) : value;
	}

	@ModifyVariable(method = "updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("HEAD"), ordinal = 1, argsOnly = true)
	private float navira$environmentEnd(float value) {
		return Tweaks.fogChanged() ? Hooks.fogEnd(value) : value;
	}

	@ModifyVariable(method = "updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("HEAD"), ordinal = 2, argsOnly = true)
	private float navira$start(float value) {
		return Tweaks.fogChanged() ? Hooks.fogStart(value) : value;
	}

	@ModifyVariable(method = "updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V", at = @At("HEAD"), ordinal = 3, argsOnly = true)
	private float navira$end(float value) {
		return Tweaks.fogChanged() ? Hooks.fogEnd(value) : value;
	}
	//#endif

	@Unique
	private static void navira$paint(Vector4f color) {
		if (Hooks.fogColor != 0 && color != null && Tweaks.fogChanged()) {
			color.x = (Hooks.fogColor >> 16 & 255) / 255F;
			color.y = (Hooks.fogColor >> 8 & 255) / 255F;
			color.z = (Hooks.fogColor & 255) / 255F;
		}
	}
}
