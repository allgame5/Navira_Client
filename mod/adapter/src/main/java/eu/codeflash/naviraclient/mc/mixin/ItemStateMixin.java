package eu.codeflash.naviraclient.mc.mixin;

import eu.codeflash.naviraclient.mc.Tweaks;
//#if MC >= 12102
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
//#else
import net.minecraft.world.entity.item.ItemEntity;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Merkt sich für das Zeichnen, ob ein Gegenstand ein Block ist und wie weit er sich im Flug gedreht hat. */
//#if MC >= 12102
@Mixin(ItemEntityRenderState.class)
//#else
@Mixin(ItemEntity.class)
//#endif
abstract class ItemStateMixin implements Tweaks.GroundItem {
	@Unique
	private boolean navira$isBlock;
	@Unique
	private float navira$angle;

	@Override
	public void navira$ground(boolean block, float tumble) {
		this.navira$isBlock = block;
		this.navira$angle = tumble;
	}

	@Override
	public boolean navira$block() {
		return this.navira$isBlock;
	}

	@Override
	public float navira$tumble() {
		return this.navira$angle;
	}
}
