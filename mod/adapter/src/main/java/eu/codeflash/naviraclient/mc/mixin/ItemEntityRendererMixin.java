package eu.codeflash.naviraclient.mc.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import eu.codeflash.naviraclient.Hooks;
import eu.codeflash.naviraclient.mc.Tweaks;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
//#if MC >= 12102
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
//#endif
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gegenstände liegen flach auf dem Boden und überschlagen sich im Flug. */
@Mixin(ItemEntityRenderer.class)
abstract class ItemEntityRendererMixin {
	/** Kein Auf und Ab. */
	//#if MC >= 12111
	@ModifyExpressionValue(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(D)F"))
	//#elif MC >= 12109
	@ModifyExpressionValue(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"))
	//#else
	@ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"))
	//#endif
	private float navira$bob(float value) {
		return Hooks.itemPhysics ? -1F : value;
	}

	//#if MC >= 12109
	@ModifyExpressionValue(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"))
	private float navira$lie(float spin, @Local(argsOnly = true) ItemEntityRenderState state, @Local(argsOnly = true) PoseStack pose) {
		return Hooks.itemPhysics ? navira$lay(pose, (Tweaks.GroundItem) state, state.bobOffset) : spin;
	}
	//#elif MC >= 12102
	@ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"))
	private float navira$lie(float spin, @Local(argsOnly = true) ItemEntityRenderState state, @Local(argsOnly = true) PoseStack pose) {
		return Hooks.itemPhysics ? navira$lay(pose, (Tweaks.GroundItem) state, state.bobOffset) : spin;
	}
	//#else
	@ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(F)F"))
	private float navira$lie(float spin, @Local(argsOnly = true) ItemEntity item, @Local(argsOnly = true) PoseStack pose) {
		if (!Hooks.itemPhysics) {
			return spin;
		}

		Tweaks.GroundItem ground = (Tweaks.GroundItem) item;
		ground.navira$ground(item.getItem().getItem() instanceof BlockItem, item.onGround() ? 0F : item.getAge() * 24F);
		return navira$lay(pose, ground, item.bobOffs);
	}
	//#endif

	//#if MC >= 12102
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
	private void navira$remember(ItemEntity item, ItemEntityRenderState state, float delta, CallbackInfo ci) {
		if (Hooks.itemPhysics) {
			((Tweaks.GroundItem) state).navira$ground(item.getItem().getItem() instanceof BlockItem, item.onGround() ? 0F : (item.getAge() + delta) * 24F);
		}
	}
	//#endif

	/** Dreht die Fläche selbst und gibt 0 zurück, damit Minecraft sie nicht noch einmal dreht. */
	@Unique
	private static float navira$lay(PoseStack pose, Tweaks.GroundItem item, float random) {
		//#if MC >= 12105
		pose.translate(0F, item.navira$block() ? -0.06F : -0.15F, 0F);
		//#else
		pose.translate(0F, item.navira$block() ? -0.125F : -0.1F, 0F);
		//#endif
		float turned = (random * 57.3F) % 360F;
		float tilted = item.navira$block() ? item.navira$tumble() : 90F + item.navira$tumble();
		//#if MC >= 260300
		pose.rotateDegrees(Axis.YP, turned);
		pose.rotateDegrees(Axis.XP, tilted);
		//#else
		pose.mulPose(Axis.YP.rotationDegrees(turned));
		pose.mulPose(Axis.XP.rotationDegrees(tilted));
		//#endif
		return 0F;
	}
}
