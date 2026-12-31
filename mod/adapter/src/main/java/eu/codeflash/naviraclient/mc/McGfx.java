package eu.codeflash.naviraclient.mc;

import eu.codeflash.naviraclient.Gfx;
import net.minecraft.client.Minecraft;
//#if MC >= 260000
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#else
import net.minecraft.client.gui.GuiGraphics;
//#endif
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
//#if MC < 12102
import com.mojang.blaze3d.systems.RenderSystem;
//#elif MC < 12106
import net.minecraft.client.renderer.RenderType;
//#elif MC < 260400
import net.minecraft.client.renderer.RenderPipelines;
//#else
import net.minecraft.client.gui.GuiPipeline;
//#endif

/** Setzt die Zeichenbefehle des Kerns um. Es gibt nur ein Objekt, die Zeichenfläche wechselt je Bild. */
final class McGfx implements Gfx {
	//#if MC >= 260000
	private GuiGraphicsExtractor graphics;

	McGfx on(GuiGraphicsExtractor graphics) {
	//#else
	private GuiGraphics graphics;

	McGfx on(GuiGraphics graphics) {
	//#endif
		this.graphics = graphics;
		return this;
	}

	@Override
	public void fill(int x1, int y1, int x2, int y2, int argb) {
		this.graphics.fill(x1, y1, x2, y2, argb);
	}

	@Override
	public void part(String path, int x, int y, int width, int height, float u, float v, int partWidth, int partHeight, int textureWidth, int textureHeight, int argb) {
		//#if MC < 12102
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		this.graphics.setColor((argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F, (argb >>> 24) / 255F);
		this.graphics.blit(Ids.of(path), x, y, width, height, u, v, partWidth, partHeight, textureWidth, textureHeight);
		this.graphics.setColor(1F, 1F, 1F, 1F);
		//#elif MC < 12106
		this.graphics.blit(RenderType::guiTextured, Ids.of(path), x, y, u, v, width, height, partWidth, partHeight, textureWidth, textureHeight, argb);
		//#elif MC < 260400
		this.graphics.blit(RenderPipelines.GUI_TEXTURED, Ids.of(path), x, y, u, v, width, height, partWidth, partHeight, textureWidth, textureHeight, argb);
		//#else
		this.graphics.blit(GuiPipeline.TEXTURED, Ids.of(path), x, y, u, v, width, height, partWidth, partHeight, textureWidth, textureHeight, argb);
		//#endif
	}

	@Override
	public void text(Object text, float x, float y, float scale, int argb, boolean shadow) {
		push(x, y, scale);
		//#if MC >= 260000
		this.graphics.text(Minecraft.getInstance().font, (Component) text, 0, 0, argb, shadow);
		//#else
		this.graphics.drawString(Minecraft.getInstance().font, (Component) text, 0, 0, argb, shadow);
		//#endif
		pop();
	}

	@Override
	public void item(int slot, int x, int y, boolean decorations) {
		draw(McGame.stack(slot), x, y, decorations);
	}

	@Override
	public void item(String id, int x, int y) {
		draw(McGame.stack(id), x, y, false);
	}

	private void draw(ItemStack stack, int x, int y, boolean decorations) {
		if (stack.isEmpty()) {
			return;
		}

		//#if MC >= 260000
		this.graphics.item(stack, x, y);
		//#else
		this.graphics.renderItem(stack, x, y);
		//#endif

		if (decorations) {
			//#if MC >= 260000
			this.graphics.itemDecorations(Minecraft.getInstance().font, stack, x, y);
			//#else
			this.graphics.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
			//#endif
		}
	}

	@Override
	public void push(float x, float y, float scale) {
		//#if MC >= 12106
		this.graphics.pose().pushMatrix();
		this.graphics.pose().translate(x, y);
		this.graphics.pose().scale(scale, scale);
		//#else
		this.graphics.pose().pushPose();
		this.graphics.pose().translate(x, y, 0F);
		this.graphics.pose().scale(scale, scale, 1F);
		//#endif
	}

	@Override
	public void pop() {
		//#if MC >= 12106
		this.graphics.pose().popMatrix();
		//#else
		this.graphics.pose().popPose();
		//#endif
	}

	@Override
	public void clip(int x1, int y1, int x2, int y2) {
		// Neuere Versionen verschieben den Ausschnitt mit, ältere nicht. Ohne Verschiebung ist es überall gleich.
		//#if MC >= 12106
		this.graphics.pose().pushMatrix();
		this.graphics.pose().identity();
		//#else
		this.graphics.pose().pushPose();
		this.graphics.pose().setIdentity();
		//#endif
		this.graphics.enableScissor(x1, y1, x2, y2);
		pop();
	}

	@Override
	public void unclip() {
		this.graphics.disableScissor();
	}
}
