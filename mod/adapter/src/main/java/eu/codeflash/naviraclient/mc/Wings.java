package eu.codeflash.naviraclient.mc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import eu.codeflash.naviraclient.Hooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
//#if MC >= 12109
import net.minecraft.client.renderer.SubmitNodeCollector;
//#else
import net.minecraft.client.renderer.MultiBufferSource;
//#endif
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
//#if MC >= 12111
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
//#else
import net.minecraft.client.renderer.RenderType;
//#endif
//#if MC >= 12109
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
//#elif MC >= 12102
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
//#else
import net.minecraft.client.player.AbstractClientPlayer;
//#endif
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Flügel am Rücken der eigenen Figur, gezeichnet aus zwei Flächen. */
//#if MC >= 12109
final class Wings extends RenderLayer<AvatarRenderState, HumanoidModel<AvatarRenderState>> {
	Wings(RenderLayerParent<AvatarRenderState, HumanoidModel<AvatarRenderState>> parent) {
//#elif MC >= 12102
final class Wings extends RenderLayer<PlayerRenderState, HumanoidModel<PlayerRenderState>> {
	Wings(RenderLayerParent<PlayerRenderState, HumanoidModel<PlayerRenderState>> parent) {
//#else
final class Wings extends RenderLayer<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>> {
	Wings(RenderLayerParent<AbstractClientPlayer, HumanoidModel<AbstractClientPlayer>> parent) {
//#endif
		super(parent);
	}

	/** Größe eines Flügels in Blöcken und wo im Bild seine Wurzel liegt. */
	private static final float SIZE = 1.55F;
	private static final float ROOT_X = 6F / 128F;
	private static final float ROOT_Y = 72F / 128F;

	//#if MC >= 12109
	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yaw, float pitch) {
		if (Hooks.wings != 0 && !state.isInvisible && Minecraft.getInstance().player != null && state.id == Minecraft.getInstance().player.getId()) {
	//#elif MC >= 12102
	@Override
	public void render(PoseStack pose, MultiBufferSource buffers, int light, PlayerRenderState state, float yaw, float pitch) {
		if (Hooks.wings != 0 && !state.isInvisible && Minecraft.getInstance().player != null && state.id == Minecraft.getInstance().player.getId()) {
	//#else
	@Override
	public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float swing, float amount, float delta, float age, float yaw, float pitch) {
		if (Hooks.wings != 0 && !player.isInvisible() && player == Minecraft.getInstance().player) {
	//#endif
			pose.pushPose();
			getParentModel().body.translateAndRotate(pose);
			pose.translate(0F, 0.22F, 0.16F);
			float beat = (float) Math.sin(System.nanoTime() / 1.0E9 * 2.2 * Hooks.wingsSpeed);
			float angle = (float) Math.toRadians(28F + 13F * beat);
			//#if MC >= 12111
			RenderType type = RenderTypes.entityTranslucent(Ids.of("textures/entity/wing.png"));
			//#else
			RenderType type = RenderType.entityTranslucent(Ids.of("textures/entity/wing.png"));
			//#endif
			//#if MC >= 12109
			collector.submitCustomGeometry(pose, type, (entry, buffer) -> draw(entry, buffer, light, angle));
			//#else
			draw(pose.last(), buffers.getBuffer(type), light, angle);
			//#endif
			pose.popPose();
		}
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer buffer, int light, float angle) {
		float cos = (float) Math.cos(angle);
		float sin = (float) Math.sin(angle);

		for (int side = -1; side <= 1; side += 2) {
			// Zwei Flächen je Flügel: So knickt er in der Mitte leicht nach hinten.
			float foldX = (0.5F - ROOT_X) * SIZE;
			float midX = side * foldX * cos;
			float midZ = foldX * sin;
			float rest = 0.5F * SIZE;
			float cosOut = (float) Math.cos(angle * 0.55F);
			float sinOut = (float) Math.sin(angle * 0.55F);
			quad(pose, buffer, light, side * -ROOT_X * SIZE * cos, -ROOT_X * SIZE * sin, 0F, midX, midZ, 0.5F, side);
			quad(pose, buffer, light, midX, midZ, 0.5F, midX + side * rest * cosOut, midZ + rest * sinOut, 1F, side);
		}
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int light, float x1, float z1, float u1, float x2, float z2, float u2, int side) {
		float top = -ROOT_Y * SIZE;
		float bottom = (1F - ROOT_Y) * SIZE;
		vertex(pose, buffer, light, x1, top, z1, u1, 0F);
		vertex(pose, buffer, light, x1, bottom, z1, u1, 1F);
		vertex(pose, buffer, light, x2, bottom, z2, u2, 1F);
		vertex(pose, buffer, light, x2, top, z2, u2, 0F);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, int light, float x, float y, float z, float u, float v) {
		buffer.addVertex(pose, x, y, z).setColor(Hooks.wings | 0xFF000000).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0F, 0F, 1F);
	}
}
