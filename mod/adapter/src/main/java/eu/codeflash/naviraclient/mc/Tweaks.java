package eu.codeflash.naviraclient.mc;

import java.time.LocalTime;

import eu.codeflash.naviraclient.Hooks;
import eu.codeflash.naviraclient.Theme;
import eu.codeflash.naviraclient.mc.mixin.OptionAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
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

	public static Component name(Entity entity, Component name) {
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

	public static Component chat(Component message) {
		if (!Hooks.chat) {
			return message;
		}

		boolean mentioned = false;

		if (Hooks.chatMention) {
			String text = message.getString(300);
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
