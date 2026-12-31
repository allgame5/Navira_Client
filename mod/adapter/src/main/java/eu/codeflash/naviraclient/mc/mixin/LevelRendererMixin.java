package eu.codeflash.naviraclient.mc.mixin;

import eu.codeflash.naviraclient.Hooks;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Farbe und Breite des Rahmens um den anvisierten Block. */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
	//#if MC < 12102
	@Unique
	private static final String NAVIRA_SHAPE = "Lnet/minecraft/client/renderer/LevelRenderer;renderShape(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/phys/shapes/VoxelShape;DDDFFFF)V";

	@ModifyArg(method = "renderHitOutline", at = @At(value = "INVOKE", target = NAVIRA_SHAPE), index = 6)
	private float navira$red(float value) {
		return Hooks.blockOutline == 0 ? value : (Hooks.blockOutline >> 16 & 255) / 255F;
	}

	@ModifyArg(method = "renderHitOutline", at = @At(value = "INVOKE", target = NAVIRA_SHAPE), index = 7)
	private float navira$green(float value) {
		return Hooks.blockOutline == 0 ? value : (Hooks.blockOutline >> 8 & 255) / 255F;
	}

	@ModifyArg(method = "renderHitOutline", at = @At(value = "INVOKE", target = NAVIRA_SHAPE), index = 8)
	private float navira$blue(float value) {
		return Hooks.blockOutline == 0 ? value : (Hooks.blockOutline & 255) / 255F;
	}

	@ModifyArg(method = "renderHitOutline", at = @At(value = "INVOKE", target = NAVIRA_SHAPE), index = 9)
	private float navira$alpha(float value) {
		return Hooks.blockOutline == 0 ? value : (Hooks.blockOutline >>> 24) / 255F;
	}
	//#elif MC < 260200
	@ModifyVariable(method = "renderHitOutline", at = @At("HEAD"), argsOnly = true)
	private int navira$color(int argb) {
		return Hooks.blockOutline == 0 ? argb : Hooks.blockOutline;
	}
	//#else
	@ModifyVariable(method = "submitHitOutline", at = @At("HEAD"), argsOnly = true)
	private int navira$color(int argb) {
		return Hooks.blockOutline == 0 ? argb : Hooks.blockOutline;
	}
	//#endif

	//#if MC >= 260200
	@ModifyVariable(method = "submitHitOutline", at = @At("HEAD"), argsOnly = true)
	private float navira$width(float width) {
		return Hooks.blockOutline == 0 ? width : width * Hooks.blockOutlineWidth / 2F;
	}
	//#elif MC >= 12111
	@ModifyVariable(method = "renderHitOutline", at = @At("HEAD"), argsOnly = true)
	private float navira$width(float width) {
		return Hooks.blockOutline == 0 ? width : width * Hooks.blockOutlineWidth / 2F;
	}
	//#endif
}
