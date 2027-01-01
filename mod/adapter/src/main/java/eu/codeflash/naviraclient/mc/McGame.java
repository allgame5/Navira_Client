package eu.codeflash.naviraclient.mc;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import eu.codeflash.naviraclient.Game;
import eu.codeflash.naviraclient.Link;
import eu.codeflash.naviraclient.Theme;
import eu.codeflash.naviraclient.Type;
import eu.codeflash.naviraclient.View;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
//#if MC >= 260400
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
//#else
import net.minecraft.client.renderer.texture.DynamicTexture;
//#endif
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
//#if MC >= 260400
import net.minecraft.core.Holder;
//#endif
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
//#if MC >= 12109
import net.minecraft.network.chat.FontDescription;
//#endif
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Beantwortet die Fragen des Kerns mit dieser Minecraft-Version. */
final class McGame implements Game {
	private static final Minecraft MC = Minecraft.getInstance();
	private static final EquipmentSlot[] SLOTS = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND };
	private static final Map<String, ItemStack> SAMPLES = new HashMap<>();
	private static final Map<String, SoundEvent> SOUNDS = new HashMap<>();

	private static final Set<String> HORSES = Set.of("horse", "donkey", "mule", "skeleton_horse", "zombie_horse", "camel", "llama", "trader_llama");

	private final KeyMapping menu;
	private boolean hitboxes;
	private int textures;
	private CameraType view;
	private String biomeId = "";
	private String biomeName = "";
	//#if MC >= 260400
	private final Map<String, TextureResources> uploaded = new HashMap<>();
	//#endif

	McGame(KeyMapping menu) {
		this.menu = menu;
	}

	static Screen screen() {
		//#if MC >= 260200
		return MC.gui.screen();
		//#else
		return MC.screen;
		//#endif
	}

	static void open(Screen screen) {
		//#if MC >= 260200
		MC.gui.setScreen(screen);
		//#else
		MC.setScreen(screen);
		//#endif
	}

	static ItemStack stack(int slot) {
		return MC.player == null ? ItemStack.EMPTY : slot >= INVENTORY ? MC.player.getInventory().getItem(slot - INVENTORY) : MC.player.getItemBySlot(SLOTS[slot]);
	}

	static ItemStack stack(String id) {
		return SAMPLES.computeIfAbsent(id, key -> new ItemStack(item(key)));
	}

	private static Item item(String id) {
		var name = Ids.parse(id);

		if (name == null || !BuiltInRegistries.ITEM.containsKey(name)) {
			return Items.AIR;
		}

		//#if MC >= 12102
		return BuiltInRegistries.ITEM.getValue(name);
		//#else
		return BuiltInRegistries.ITEM.get(name);
		//#endif
	}

	// ---------------------------------------------------------------- Text und Bild

	@Override
	public Object text(String text, Type type) {
		//#if MC >= 12109
		return Component.literal(text).withStyle(style -> style.withFont(new FontDescription.Resource(Ids.of(type.font))));
		//#else
		return Component.literal(text).withStyle(style -> style.withFont(Ids.of(type.font)));
		//#endif
	}

	@Override
	public int width(Object text) {
		return MC.font.width((Component) text);
	}

	@Override
	public int guiWidth() {
		return MC.getWindow().getGuiScaledWidth();
	}

	@Override
	public int guiHeight() {
		return MC.getWindow().getGuiScaledHeight();
	}

	@Override
	public double guiScale() {
		return MC.getWindow().getGuiScale();
	}

	@Override
	public String upload(int[] argb, int width, int height) {
		NativeImage image = new NativeImage(NativeImage.Format.RGBA, width, height, false);

		for (int y = 0, i = 0; y < height; y++) {
			for (int x = 0; x < width; x++, i++) {
				int color = argb[i];
				//#if MC >= 12102
				image.setPixel(x, y, color);
				//#else
				image.setPixelRGBA(x, y, color & 0xFF00FF00 | (color & 0xFF) << 16 | color >> 16 & 0xFF);
				//#endif
			}
		}

		String path = "dynamic/" + this.textures++;
		//#if MC >= 260400
		TextureResources resources;

		try (image) {
			resources = TextureResources.from2dImage(() -> "Navira Client " + path, image);
		}

		this.uploaded.put(path, resources);
		MC.getTextureManager().registerProvider(Ids.of(path), new ExternalTextureProvider(resources));
		//#elif MC >= 12105
		MC.getTextureManager().register(Ids.of(path), new DynamicTexture(() -> "Navira Client " + path, image));
		//#else
		MC.getTextureManager().register(Ids.of(path), new DynamicTexture(image));
		//#endif
		return path;
	}

	@Override
	public void release(String texture) {
		MC.getTextureManager().release(Ids.of(texture));
		//#if MC >= 260400
		TextureResources resources = this.uploaded.remove(texture);

		if (resources != null) {
			resources.close();
		}
		//#endif
	}

	// ---------------------------------------------------------------- Zustand

	@Override
	public boolean german() {
		return MC.getLanguageManager().getSelected().startsWith("de");
	}

	@Override
	public boolean inWorld() {
		return MC.level != null && MC.player != null;
	}

	@Override
	public boolean screenOpen() {
		return screen() != null;
	}

	private static boolean debug() {
		//#if MC >= 12111
		return MC.debugEntries.isOverlayVisible();
		//#elif MC >= 12109
		return MC.debugEntries.isF3Visible();
		//#else
		return MC.getDebugOverlay().showDebugScreen();
		//#endif
	}

	@Override
	public boolean hudHidden() {
		//#if MC >= 260200
		return MC.gui.hud.isHidden() || debug();
		//#else
		return MC.options.hideGui || debug();
		//#endif
	}

	@Override
	public int fps() {
		return MC.getFps();
	}

	@Override
	public int ping() {
		if (MC.getConnection() == null || MC.player == null || MC.hasSingleplayerServer()) {
			return -1;
		}

		PlayerInfo info = MC.getConnection().getPlayerInfo(MC.player.getUUID());
		return info == null ? -1 : info.getLatency();
	}

	@Override
	public String playerName() {
		return MC.getUser().getName();
	}

	@Override
	public boolean playerList() {
		return MC.options.keyPlayerList.isDown();
	}

	@Override
	public String serverAddress() {
		ServerData server = MC.getCurrentServer();
		return MC.level == null || MC.hasSingleplayerServer() || server == null ? "" : server.ip;
	}

	@Override
	public String worldName() {
		return MC.getSingleplayerServer() == null ? "" : MC.getSingleplayerServer().getWorldData().getLevelName();
	}

	@Override
	public String dimension() {
		//#if MC >= 12111
		return MC.level == null ? "" : MC.level.dimension().identifier().toString();
		//#else
		return MC.level == null ? "" : MC.level.dimension().location().toString();
		//#endif
	}

	@Override
	public String biome() {
		if (MC.level == null || MC.player == null) {
			return "";
		}

		String id = MC.level.getBiome(MC.player.blockPosition()).getRegisteredName();

		// Der Name steht sonst jede Sekunde mehrmals neu im Speicher, obwohl er sich kaum ändert.
		if (!id.equals(this.biomeId)) {
			this.biomeId = id;
			this.biomeName = Component.translatable("biome." + id.replace(':', '.').replace('/', '.')).getString(40);
		}

		return this.biomeName;
	}

	@Override
	public long dayTime() {
		//#if MC >= 260000
		return MC.level == null ? 0L : MC.level.getOverworldClockTime();
		//#else
		return MC.level == null ? 0L : MC.level.getDayTime();
		//#endif
	}

	@Override
	public int light() {
		return MC.level == null || MC.player == null ? 15 : MC.level.getBrightness(LightLayer.BLOCK, MC.player.blockPosition());
	}

	@Override
	public int food() {
		return MC.player == null ? 20 : MC.player.getFoodData().getFoodLevel();
	}

	@Override
	public float saturation() {
		return MC.player == null ? 5F : MC.player.getFoodData().getSaturationLevel();
	}

	@Override
	public int level() {
		return MC.player == null ? 0 : MC.player.experienceLevel;
	}

	@Override
	public float experience() {
		return MC.player == null ? 0F : MC.player.experienceProgress;
	}

	@Override
	public int players() {
		return MC.getConnection() == null || MC.hasSingleplayerServer() ? -1 : MC.getConnection().getListedOnlinePlayers().size();
	}

	@Override
	public void hold(int action, boolean down) {
		KeyMapping key = action == SPRINT ? MC.options.keySprint : MC.options.keyShift;
		boolean switches = (action == SPRINT ? MC.options.toggleSprint() : MC.options.toggleCrouch()).get();

		// Steht die Taste in den Optionen auf „Umschalten“, wechselt jedes Drücken den Zustand.
		if (key.isDown() != down) {
			key.setDown(switches || down);
		}
	}

	@Override
	public void respawn() {
		if (MC.player != null && MC.player.isDeadOrDying()) {
			MC.player.respawn();
		}
	}

	@Override
	public double x() {
		return MC.player == null ? 0.0 : MC.player.getX();
	}

	@Override
	public double y() {
		return MC.player == null ? 64.0 : MC.player.getY();
	}

	@Override
	public double z() {
		return MC.player == null ? 0.0 : MC.player.getZ();
	}

	@Override
	public float yaw() {
		return MC.player == null ? 0F : MC.player.getYRot();
	}

	@Override
	public float pitch() {
		return MC.player == null ? 0F : MC.player.getXRot();
	}

	@Override
	public float health() {
		return MC.player == null ? 20F : MC.player.getHealth();
	}

	@Override
	public int hurtTime() {
		return MC.player == null ? 0 : MC.player.hurtTime;
	}

	@Override
	public float attackCooldown() {
		return MC.player == null ? 1F : MC.player.getAttackStrengthScale(0F);
	}

	@Override
	public double reach() {
		return MC.player == null ? 3.0 : MC.player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
	}

	@Override
	public boolean crosshair() {
		return MC.options.getCameraType().isFirstPerson() && MC.player != null && !MC.player.isSpectator() && screen() == null;
	}

	@Override
	public boolean held(int action) {
		return (switch (action) {
			case FORWARD -> MC.options.keyUp;
			case LEFT -> MC.options.keyLeft;
			case BACK -> MC.options.keyDown;
			case RIGHT -> MC.options.keyRight;
			case JUMP -> MC.options.keyJump;
			case SNEAK -> MC.options.keyShift;
			case ATTACK -> MC.options.keyAttack;
			default -> MC.options.keyUse;
		}).isDown();
	}

	// ---------------------------------------------------------------- Gegenstände und Effekte

	@Override
	public boolean hasItem(int slot) {
		return !stack(slot).isEmpty();
	}

	@Override
	public int itemDamage(int slot) {
		return stack(slot).getDamageValue();
	}

	@Override
	public int itemMaxDamage(int slot) {
		ItemStack stack = stack(slot);
		return stack.isDamageableItem() ? stack.getMaxDamage() : 0;
	}

	@Override
	public String itemId(int slot) {
		return BuiltInRegistries.ITEM.getKey(stack(slot).getItem()).toString();
	}

	@Override
	public String itemName(int slot) {
		return stack(slot).getHoverName().getString(60);
	}

	@Override
	public int itemCount(int slot) {
		return stack(slot).getCount();
	}

	@Override
	public float cooldown(int slot) {
		ItemStack stack = stack(slot);

		if (MC.player == null || stack.isEmpty()) {
			return 0F;
		}

		//#if MC >= 12102
		return MC.player.getCooldowns().getCooldownPercent(stack, 0F);
		//#else
		return MC.player.getCooldowns().getCooldownPercent(stack.getItem(), 0F);
		//#endif
	}

	@Override
	public float using() {
		if (MC.player == null || !MC.player.isUsingItem()) {
			return -1F;
		}

		ItemStack stack = MC.player.getUseItem();
		int ticks = stack.getUseDuration(MC.player);

		// Bogen und Dreizack lassen sich beliebig lange halten, sind aber nach fester Zeit bereit.
		if (ticks > 1000) {
			String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
			ticks = id.equals("bow") ? 20 : id.equals("trident") ? 10 : 0;
		}

		return ticks <= 0 ? -1F : Math.min(1F, (float) MC.player.getTicksUsingItem() / ticks);
	}

	@Override
	public int countItem(String id) {
		if (MC.player == null) {
			return 0;
		}

		Item wanted = stack(id).getItem();
		Inventory inventory = MC.player.getInventory();
		int count = 0;

		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);

			if (!stack.isEmpty() && stack.getItem() == wanted) {
				count += stack.getCount();
			}
		}

		return count;
	}

	@Override
	public int countArrows() {
		if (MC.player == null) {
			return 0;
		}

		Inventory inventory = MC.player.getInventory();
		int count = 0;

		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);

			if (stack.getItem() instanceof ArrowItem) {
				count += stack.getCount();
			}
		}

		return count;
	}

	@Override
	public boolean itemExists(String id) {
		return item(id) != Items.AIR;
	}

	@Override
	public int effects(Effect[] out) {
		if (MC.player == null) {
			return 0;
		}

		int count = 0;

		for (MobEffectInstance instance : MC.player.getActiveEffects()) {
			if (count == out.length) {
				break;
			}

			var effect = instance.getEffect().value();
			Effect entry = out[count++];
			entry.id = String.valueOf(BuiltInRegistries.MOB_EFFECT.getKey(effect));
			entry.name = effect.getDisplayName().getString(60);
			entry.level = instance.getAmplifier() + 1;
			entry.ticks = instance.isInfiniteDuration() ? -1 : instance.getDuration();
			entry.color = 0xFF000000 | effect.getColor();
		}

		return count;
	}

	// ---------------------------------------------------------------- Andere Lebewesen

	private static String skin(AbstractClientPlayer player) {
		//#if MC >= 12109
		return player.getSkin().body().texturePath().toString();
		//#else
		return player.getSkin().texture().toString();
		//#endif
	}

	private static String skin(PlayerInfo player) {
		//#if MC >= 12109
		return player.getSkin().body().texturePath().toString();
		//#else
		return player.getSkin().texture().toString();
		//#endif
	}

	static String name(PlayerInfo player) {
		//#if MC >= 12109
		return player.getProfile().name();
		//#else
		return player.getProfile().getName();
		//#endif
	}

	static UUID id(PlayerInfo player) {
		//#if MC >= 12109
		return player.getProfile().id();
		//#else
		return player.getProfile().getId();
		//#endif
	}

	@Override
	public String skin() {
		return MC.player == null ? "" : skin(MC.player);
	}

	@Override
	public List<Online> online() {
		List<Online> players = new ArrayList<>();

		if (MC.getConnection() == null || MC.player == null) {
			return players;
		}

		for (PlayerInfo info : MC.getConnection().getListedOnlinePlayers()) {
			String name = name(info);

			// Manche Server füllen die Liste mit Platzhaltern auf.
			if (!id(info).equals(MC.player.getUUID()) && name.matches("[A-Za-z0-9_]{1,16}")) {
				Online player = new Online();
				player.id = id(info);
				player.name = name;
				player.skin = skin(info);
				player.ping = info.getLatency();
				player.navira = Link.usesNavira(id(info));
				players.add(player);
			}
		}

		players.sort(Comparator.comparing(player -> player.name, String.CASE_INSENSITIVE_ORDER));
		return players;
	}

	@Override
	public boolean lookingAt(Target out, double range) {
		if (MC.level == null || MC.player == null) {
			return false;
		}

		Vec3 eye = MC.player.getEyePosition();
		Vec3 end = eye.add(MC.player.getLookAngle().scale(range));
		Player nearest = null;
		double best = range * range;

		for (Player player : MC.level.players()) {
			double distance = player.distanceToSqr(MC.player);

			// Figuren des Servers sehen aus wie Spieler, stehen aber nicht in der Liste.
			if (player != MC.player && distance < best && !player.isSpectator() && !player.isInvisibleTo(MC.player) && player.getBoundingBox().inflate(0.25).clip(eye, end).isPresent()
					&& MC.getConnection() != null && MC.getConnection().getPlayerInfo(player.getUUID()) != null && MC.player.hasLineOfSight(player)) {
				nearest = player;
				best = distance;
			}
		}

		return nearest != null && fill(nearest, out);
	}

	@Override
	public int weather() {
		return MC.level == null || !MC.level.isRaining() ? 0 : MC.level.isThundering() ? 2 : 1;
	}

	@Override
	public String packs() {
		StringBuilder packs = new StringBuilder();

		for (String id : MC.getResourcePackRepository().getSelectedIds()) {
			// Eingebaute und die von Mods fehlen, hier zählen nur selbst installierte.
			if (id.startsWith("file/")) {
				String name = id.substring(5).replaceAll("(?i)\\.zip$|§.", "").strip();
				packs.insert(0, packs.isEmpty() ? name : name + ", ");
			}
		}

		return packs.toString();
	}

	@Override
	public boolean gliding() {
		return MC.player != null && MC.player.isFallFlying();
	}

	private static net.minecraft.world.level.block.Block aimedBlock() {
		return MC.level != null && MC.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? MC.level.getBlockState(hit.getBlockPos()).getBlock() : null;
	}

	@Override
	public String blockId() {
		var block = aimedBlock();
		return block == null ? "" : BuiltInRegistries.BLOCK.getKey(block).toString();
	}

	@Override
	public String blockName() {
		var block = aimedBlock();
		return block == null ? "" : block.getName().getString(60);
	}

	@Override
	public boolean horse(double[] out) {
		Entity entity = MC.player == null ? null : MC.player.getVehicle() != null ? MC.player.getVehicle() : MC.hitResult instanceof EntityHitResult hit ? hit.getEntity() : null;

		if (!(entity instanceof LivingEntity living) || !HORSES.contains(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath())) {
			return false;
		}

		double jump = living.getAttributeValue(Attributes.JUMP_STRENGTH);
		out[0] = living.getAttributeValue(Attributes.MOVEMENT_SPEED) * 42.16;
		out[1] = Math.max(0.0, -0.1817584952 * jump * jump * jump + 3.689713992 * jump * jump + 2.128599134 * jump - 0.343930367);
		out[2] = living.getMaxHealth();
		return true;
	}

	@Override
	public int tnt(double[] places, int[] fuses) {
		int count = 0;

		if (MC.level != null) {
			for (Entity entity : MC.level.entitiesForRendering()) {
				if (entity instanceof PrimedTnt tnt) {
					places[3 * count] = tnt.getX();
					places[3 * count + 1] = tnt.getY();
					places[3 * count + 2] = tnt.getZ();
					fuses[count++] = tnt.getFuse();

					if (count == fuses.length) {
						break;
					}
				}
			}
		}

		return count;
	}

	@Override
	public void hitboxes(boolean on) {
		if (this.hitboxes == on) {
			return;
		}

		this.hitboxes = on;
		//#if MC >= 12109
		MC.debugEntries.setStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES, on ? net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.ALWAYS_ON : net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.NEVER);
		//#else
		MC.getEntityRenderDispatcher().setRenderHitBoxes(on);
		//#endif
	}

	private static boolean fill(Entity entity, Target out) {
		if (!(entity instanceof LivingEntity living) || entity == MC.player) {
			return false;
		}

		out.id = living.getId();
		out.uuid = living.getUUID();
		out.name = living.getName().getString(40);
		out.health = living.getHealth();
		out.maxHealth = living.getMaxHealth();
		out.armor = living.getArmorValue();
		out.hurtTime = living.hurtTime;
		out.dead = living.isDeadOrDying();
		out.player = living instanceof Player;
		out.skin = living instanceof AbstractClientPlayer player ? skin(player) : "";
		out.distance = living.distanceTo(MC.player);
		out.height = living.getBbHeight();
		out.x = living.getX();
		out.y = living.getY();
		out.z = living.getZ();
		return true;
	}

	@Override
	public boolean aimedAt(Target out) {
		HitResult hit = MC.hitResult;
		// Unsichtbare verrät auch die Anzeige nicht.
		return hit instanceof EntityHitResult result && MC.player != null && !result.getEntity().isInvisibleTo(MC.player) && fill(result.getEntity(), out);
	}

	@Override
	public boolean entity(int id, Target out) {
		Entity entity = MC.level == null ? null : MC.level.getEntity(id);
		return entity != null && fill(entity, out);
	}

	private static Camera camera() {
		//#if MC >= 260200
		return MC.gameRenderer.mainCamera();
		//#else
		return MC.gameRenderer.getMainCamera();
		//#endif
	}

	private static Vec3 cameraPosition() {
		//#if MC >= 12111
		return camera().position();
		//#else
		return camera().getPosition();
		//#endif
	}

	@Override
	public double cameraX() {
		return cameraPosition().x;
	}

	@Override
	public double cameraY() {
		return cameraPosition().y;
	}

	@Override
	public double cameraZ() {
		return cameraPosition().z;
	}

	@Override
	public float cameraYaw() {
		//#if MC >= 12111
		return camera().yRot();
		//#else
		return camera().getYRot();
		//#endif
	}

	@Override
	public float cameraPitch() {
		//#if MC >= 12111
		return camera().xRot();
		//#else
		return camera().getXRot();
		//#endif
	}

	// ---------------------------------------------------------------- Aktionen

	@Override
	public void sound(String id, float volume, float pitch) {
		SoundEvent sound = SOUNDS.computeIfAbsent(id, key -> SoundEvent.createVariableRangeEvent(Ids.parse(key)));
		//#if MC >= 260400
		MC.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(sound), pitch, volume));
		//#else
		MC.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
		//#endif
	}

	@Override
	public void sendChat(String message) {
		if (MC.getConnection() != null) {
			MC.getConnection().sendChat(message);
		}
	}

	@Override
	public void sendCommand(String command) {
		if (MC.getConnection() != null) {
			MC.getConnection().sendCommand(command);
		}
	}

	@Override
	public void tell(String message) {
		Component text = Component.empty().append(Component.literal("Navira » ").withStyle(style -> style.withColor(Theme.current().color()))).append(Component.literal(message));
		//#if MC >= 260200
		MC.gui.hud.getChat().addClientSystemMessage(text);
		//#elif MC >= 260000
		MC.gui.getChat().addClientSystemMessage(text);
		//#else
		MC.gui.getChat().addMessage(text);
		//#endif
	}

	@Override
	public void show(View view) {
		Screen parent = screen();
		// Zwischen Menü und HUD-Editor wechseln soll nicht jedes Mal eine Ebene tiefer führen.
		open(new ViewScreen(view, parent instanceof ViewScreen before ? before.parent : MC.level != null && !(parent instanceof net.minecraft.client.gui.screens.PauseScreen) ? null : parent));
	}

	@Override
	public void closeScreen() {
		if (screen() instanceof ViewScreen view) {
			open(view.parent);
		}
	}

	@Override
	public void connect(String address) {
		if (ServerAddress.isValidAddress(address) && MC.level == null) {
			TitleScreen title = new TitleScreen();
			ConnectScreen.startConnecting(title, MC, ServerAddress.parseString(address), new ServerData(address, address, ServerData.Type.OTHER), false, null);
		}
	}

	@Override
	public void thirdPerson(boolean on) {
		if (on) {
			this.view = MC.options.getCameraType();
			MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		} else if (this.view != null) {
			MC.options.setCameraType(this.view);
			this.view = null;
		}
	}

	// ---------------------------------------------------------------- Tasten und Dateien

	private static InputConstants.Key key(String name) {
		try {
			return InputConstants.getKey(name);
		} catch (IllegalArgumentException e) {
			return InputConstants.UNKNOWN;
		}
	}

	@Override
	public String keyLabel(String key) {
		return key(key).getDisplayName().getString(40);
	}

	@Override
	public String keyConflict(String key) {
		for (KeyMapping other : MC.options.keyMappings) {
			// Die Debug-Tasten gelten nur zusammen mit F3.
			if (!other.isUnbound() && !other.getName().startsWith("key.debug.") && other.saveString().equals(key)) {
				return Component.translatable(other.getName()).getString(40);
			}
		}

		return "";
	}

	@Override
	public String menuKey() {
		return this.menu.saveString();
	}

	@Override
	public void setMenuKey(String key) {
		this.menu.setKey(key(key));
		KeyMapping.resetMapping();
		MC.options.save();
	}

	@Override
	public String clipboard() {
		return MC.keyboardHandler.getClipboard();
	}

	@Override
	public void setClipboard(String text) {
		MC.keyboardHandler.setClipboard(text);
	}

	@Override
	public Path gameDir() {
		return MC.gameDirectory.toPath();
	}

	@Override
	public void openFile(Path file) {
		//#if MC >= 260300
		com.mojang.blaze3d.Blaze3D.openUri(file.toUri());
		//#elif MC >= 12111
		net.minecraft.util.Util.getPlatform().openPath(file);
		//#else
		net.minecraft.Util.getPlatform().openPath(file);
		//#endif
	}

	static LocalPlayer player() {
		return MC.player;
	}
}
