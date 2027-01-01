package eu.codeflash.naviraclient.mc;

import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

import eu.codeflash.naviraclient.Hooks;
import eu.codeflash.naviraclient.Link;
import eu.codeflash.naviraclient.Social;
import eu.codeflash.naviraclient.Client;
import eu.codeflash.naviraclient.Theme;
import eu.codeflash.naviraclient.mc.mixin.OptionAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
//#if MC >= 12109
import net.minecraft.network.chat.FontDescription;
//#else
import net.minecraft.resources.ResourceLocation;
//#endif
//#if MC >= 260000
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#else
import net.minecraft.client.gui.GuiGraphics;
//#endif
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Was die Eingriffe in Minecraft gemeinsam brauchen. */
public final class Tweaks {
	/** Kann die Farbe getroffener Lebewesen ändern. Meldet sich selbst an, sobald Minecraft die Textur anlegt. */
	public interface HitPaint {
		void navira$paint(int argb);
	}

	/** Liegende Gegenstände, siehe ItemStateMixin. */
	public interface GroundItem {
		void navira$ground(boolean block, float tumble);

		boolean navira$block();

		float navira$tumble();
	}

	private static final int VANILLA_HIT = 0xB2FF0000;

	/** Für jede GUI-Größe eine Schrift mit passend aufgelösten Logos. */
	private static final int SIZES = 6;
	/** Über den Köpfen ist die Größe beliebig, diese hier sieht nah und fern gut aus. */
	private static final int TAG_SIZE = 4;
	//#if MC >= 12109
	private static final FontDescription[] FONTS = new FontDescription[SIZES];
	//#else
	private static final ResourceLocation[] FONTS = new ResourceLocation[SIZES];
	//#endif
	private static final Component[] LOGOS = new Component[SIZES];
	/** Schmaler Abstand zwischen Logo und Name, ein normales Leerzeichen wirkt zu breit. */
	private static final String GAP = "\uE010";
	private static final McGfx GFX = new McGfx();
	private static int logoShape = -1;
	private static int logoColor;

	static {
		for (int i = 0; i < SIZES; i++) {
			//#if MC >= 12109
			FONTS[i] = new FontDescription.Resource(Ids.of("badge_" + (i + 1)));
			//#else
			FONTS[i] = Ids.of("badge_" + (i + 1));
			//#endif
		}
	}

	public static HitPaint hitPaint;
	/** Farbe für die nächste angelegte Textur, 0: das Rot von Minecraft. */
	public static int newHitColor;
	private static int painted;
	/** Helligkeit aus den Einstellungen von Minecraft, solange Fullbright sie überschreibt. */
	private static Double brightness;

	private Tweaks() {
	}

	static void tick() {
		if (painted != Hooks.hitColor && hitPaint != null) {
			painted = Hooks.hitColor;
			hitPaint.navira$paint(painted == 0 ? VANILLA_HIT : painted);
		}

		OptionInstance<Double> gamma = Minecraft.getInstance().options.gamma();

		if (Hooks.brightness > 0.0) {
			if (gamma.get() <= 1.0) {
				brightness = gamma.get();
			}

			if (gamma.get() != Hooks.brightness) {
				((OptionAccess) (Object) gamma).navira$set(Hooks.brightness);
			}
		} else {
			restoreBrightness();
		}
	}

	/** Vor dem Speichern: In der options.txt soll nur der echte Wert landen. */
	public static void restoreBrightness() {
		if (brightness != null) {
			((OptionAccess) (Object) Minecraft.getInstance().options.gamma()).navira$set(brightness);
			brightness = null;
		}
	}

	public static boolean own(Object entity) {
		return entity instanceof LocalPlayer && entity == Minecraft.getInstance().player;
	}

	/** Unter Wasser und in Lava bleibt der Nebel, wie er ist. */
	public static boolean fogChanged() {
		LocalPlayer player = Minecraft.getInstance().player;
		return (Hooks.fogDistance != 1F || Hooks.fogColor != 0) && player != null && !player.isUnderWater() && !player.isInLava();
	}

	private static boolean marked(UUID player) {
		boolean own = Minecraft.getInstance().player != null && player.equals(Minecraft.getInstance().player.getUUID());
		return Hooks.badge >= 0 && (own ? Hooks.badgeOwn : Link.usesNavira(player));
	}

	/** Setzt das Navira-Logo neben den Namen, wenn der Spieler gerade mit Navira spielt. */
	public static Component badge(UUID player, Component name, int size) {
		if (!marked(player)) {
			return name;
		}

		int index = Math.max(1, Math.min(SIZES, size)) - 1;
		Component logo = logo(index);
		return Hooks.badgeAfter ? Component.empty().append(name).append(part(GAP, index, 0)).append(logo) : Component.empty().append(logo).append(part(GAP, index, 0)).append(name);
	}

	/** Freunde und Navira-Spieler in Farbe. Was der Server davor oder dahinter schreibt, bleibt, wie es ist. */
	private static Component color(UUID id, String player, Component name) {
		if (Hooks.friendColor != 0 && Social.friend(player)) {
			Component colored = recolor(name, player, Hooks.friendColor, Hooks.friendColor);
			return Hooks.friendHeart ? Component.empty().append(Component.literal("❤ ").withStyle(style -> style.withColor(Hooks.friendColor & 0xFFFFFF))).append(colored) : colored;
		}

		return Hooks.badgeNames == 0 || !marked(id) ? name : recolor(name, player, Hooks.badgeColor, Hooks.badgeNames == 1 ? Hooks.badgeColor : Hooks.badgeSecond);
	}

	private static Component recolor(Component name, String player, int from, int to) {
		MutableComponent out = Component.empty();
		//#if MC >= 260400
		name.visitUnbounded((style, text) -> {
		//#else
		name.visit((style, text) -> {
		//#endif
			int at = text.indexOf(player);

			if (at < 0) {
				out.append(Component.literal(text).setStyle(style));
				return Optional.empty();
			}

			out.append(Component.literal(text.substring(0, at)).setStyle(style));

			if (from == to) {
				out.append(Component.literal(player).setStyle(style.withColor(from & 0xFFFFFF)));
			} else {
				for (int i = 0; i < player.length(); i++) {
					int color = Hooks.blend(from, to, (float) i / Math.max(1, player.length() - 1));
					out.append(Component.literal(player.substring(i, i + 1)).setStyle(style.withColor(color & 0xFFFFFF)));
				}
			}

			out.append(Component.literal(text.substring(at + player.length())).setStyle(style));
			return Optional.empty();
		}, Style.EMPTY);
		return out;
	}

	/** Logo vor der Nachricht, wenn vorne der Name eines Navira-Spielers steht. Server schreiben den Chat alle etwas anders. */
	private static Component sender(Component message) {
		if (!Hooks.badgeChat || Hooks.badge < 0 || Minecraft.getInstance().getConnection() == null) {
			return message;
		}

		String text = message.getString(80);
		int end = -1;

		for (String mark : new String[] { ":", ">", "»" }) {
			int at = text.indexOf(mark);
			end = at > 0 && (end < 0 || at < end) ? at : end;
		}

		if (end < 0) {
			return message;
		}

		for (String word : text.substring(0, end).split("[^A-Za-z0-9_]+")) {
			PlayerInfo player = word.length() < 3 || word.length() > 16 ? null : Minecraft.getInstance().getConnection().getPlayerInfo(word);

			if (player != null && marked(McGame.id(player))) {
				int size = Math.max(1, Math.min(SIZES, (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale()))) - 1;
				return Component.empty().append(logo(size)).append(part(GAP, size, 0)).append(message);
			}
		}

		return message;
	}

	//#if MC >= 260000
	public static void ping(GuiGraphicsExtractor graphics, int right, int y, int ping) {
	//#else
	public static void ping(GuiGraphics graphics, int right, int y, int ping) {
	//#endif
		Client.tabPing(GFX.on(graphics), right, y, ping);
	}

	/** Zwei Zeichen übereinander: die gefärbte Form, ein Schritt zurück, das N. Siehe font/badge_*.json. */
	private static Component logo(int size) {
		if (logoShape != Hooks.badge || logoColor != Hooks.badgeColor) {
			logoShape = Hooks.badge;
			logoColor = Hooks.badgeColor;
			java.util.Arrays.fill(LOGOS, null);
		}

		if (LOGOS[size] == null) {
			var logo = Component.empty().append(part(String.valueOf((char) (0xE001 + logoShape)), size, logoColor));

			if (Hooks.badgeLetter) {
				logo.append(part("\uE000" + (char) (0xE021 + logoShape), size, Hooks.letter(logoColor)));
			}

			LOGOS[size] = logo;
		}

		return LOGOS[size];
	}

	private static Component part(String text, int size, int color) {
		//#if MC >= 12104
		// Ohne Schatten, er würde das kleine Bild nur verschmieren.
		return Component.literal(text).withStyle(style -> style.withColor(color & 0xFFFFFF).withFont(FONTS[size]).withShadowColor(0));
		//#else
		return Component.literal(text).withStyle(style -> style.withColor(color & 0xFFFFFF).withFont(FONTS[size]));
		//#endif
	}

	/** Name in der Spielerliste. */
	public static Component tab(PlayerInfo player, Component name) {
		if (name == null) {
			return null;
		}

		Component shown = color(McGame.id(player), McGame.name(player), name);
		return Hooks.badgeTab ? badge(McGame.id(player), shown, (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale())) : shown;
	}

	public static Component name(Entity entity, Component name) {
		Component shown = tag(entity, name);

		if (shown == null || !(entity instanceof Player)) {
			return shown;
		}

		if (Hooks.friendColor != 0 || Hooks.badgeNames != 0) {
			shown = color(entity.getUUID(), entity.getName().getString(), shown);
		}

		return Hooks.badgeName ? badge(entity.getUUID(), shown, TAG_SIZE) : shown;
	}

	private static Component tag(Entity entity, Component name) {
		if (!Hooks.nametags || name == null || !(entity instanceof Player player)) {
			return name;
		}

		Component shown = Hooks.nametagColor == 0 ? name : Component.literal(name.getString(100)).withStyle(style -> style.withColor(Hooks.nametagColor & 0xFFFFFF));

		if (!Hooks.nametagHealth) {
			return shown;
		}

		int health = Math.round(((LivingEntity) player).getHealth());
		int color = health > 10 ? 0x58D39B : health > 5 ? 0xFFCF5C : 0xFF7A7A;
		return Component.empty().append(shown).append(Component.literal(" " + health + "❤").withStyle(style -> style.withColor(color)));
	}

	/** Ob der eigene Name über der Figur stehen soll. Im Inventar nicht. */
	public static boolean ownName(Entity entity) {
		return Hooks.nametagOwn && own(entity) && McGame.screen() == null;
	}

	public static Component chat(Component original) {
		Component message = sender(original);

		if (!Hooks.chat) {
			return message;
		}

		boolean mentioned = false;

		if (Hooks.chatMention) {
			String text = original.getString(300);
			String name = Minecraft.getInstance().getUser().getName();
			int at = text.indexOf(name);
			// Am Anfang steht der Absender. Eigene Nachrichten sind keine Erwähnung.
			mentioned = at > 0 && !text.startsWith("<" + name) && text.indexOf(": ") < at;
		}

		if (!Hooks.chatTime && !mentioned) {
			return message;
		}

		var line = Component.empty();

		if (Hooks.chatTime) {
			LocalTime now = LocalTime.now();
			String time = (now.getHour() < 10 ? "0" : "") + now.getHour() + (now.getMinute() < 10 ? ":0" : ":") + now.getMinute() + " ";
			line.append(Component.literal(time).withStyle(style -> style.withColor(0x8791A8)));
		}

		if (mentioned) {
			line.append(Component.literal("● ").withStyle(style -> style.withColor(Theme.current().color())));
		}

		return line.append(message);
	}
}
