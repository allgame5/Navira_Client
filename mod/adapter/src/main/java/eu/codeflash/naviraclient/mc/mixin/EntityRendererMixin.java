package eu.codeflash.naviraclient.mc.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import eu.codeflash.naviraclient.mc.Tweaks;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Text der Namensschilder. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
	//#if MC >= 12102
	@ModifyReturnValue(method = "getNameTag", at = @At("RETURN"))
	private Component navira$name(Component name, Entity entity) {
		return Tweaks.name(entity, name);
	}
	//#else
	@ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getDisplayName()Lnet/minecraft/network/chat/Component;"))
	private Component navira$name(Component name, @Local(argsOnly = true) Entity entity) {
		return Tweaks.name(entity, name);
	}
	//#endif
}
