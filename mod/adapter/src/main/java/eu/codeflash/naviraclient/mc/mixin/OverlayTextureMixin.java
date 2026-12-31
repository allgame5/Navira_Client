package eu.codeflash.naviraclient.mc.mixin;

import eu.codeflash.naviraclient.mc.Tweaks;
//#if MC >= 260400
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.renderpearl.api.textures.GpuTextureView;
//#else
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
//#endif
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Die obere Hälfte dieser kleinen Textur ist die Farbe getroffener Lebewesen. */
@Mixin(OverlayTexture.class)
abstract class OverlayTextureMixin implements Tweaks.HitPaint {
	//#if MC >= 260400
	@Shadow
	@Final
	@Mutable
	private GpuTextureView textureView;

	/** Das Rot, mit dem Minecraft die Textur anlegt. */
	@ModifyExpressionValue(method = "<init>", at = @At(value = "CONSTANT", args = "intValue=-1291911168"))
	private int navira$color(int argb) {
		return Tweaks.newHitColor == 0 ? argb : Tweaks.newHitColor;
	}
	//#else
	@Shadow
	@Final
	private DynamicTexture texture;
	//#endif

	@Inject(method = "<init>", at = @At("RETURN"))
	private void navira$remember(CallbackInfo ci) {
		if (Tweaks.hitPaint == null) {
			Tweaks.hitPaint = this;
		}
	}

	@Override
	public void navira$paint(int argb) {
		//#if MC >= 260400
		// Diese Textur lässt sich nachträglich nicht mehr beschreiben, also eine neue in der richtigen Farbe.
		Tweaks.newHitColor = argb;
		GpuTextureView before = this.textureView;
		this.textureView = new OverlayTexture().getTextureView();
		before.close();
		//#else
		NativeImage image = this.texture.getPixels();

		if (image == null) {
			return;
		}

		for (int y = 0; y < 8; y++) {
			for (int x = 0; x < 16; x++) {
				//#if MC >= 12102
				image.setPixel(x, y, argb);
				//#else
				image.setPixelRGBA(x, y, argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF);
				//#endif
			}
		}

		this.texture.upload();
		//#endif
	}
}
