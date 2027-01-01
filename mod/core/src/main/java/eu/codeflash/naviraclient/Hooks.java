package eu.codeflash.naviraclient;

/**
 * Werte, die die Eingriffe in Minecraft in jedem Bild lesen. Es sind einfache Felder, damit eine ausgeschaltete Funktion
 * nur einen Vergleich kostet.
 */
public final class Hooks {
	/** Sichtfeld wird durch diesen Wert geteilt. */
	public static float zoom = 1F;
	static float zoomTarget = 1F;
	static boolean zoomSmooth;
	private static long zoomed;
	/** Senkrechtes Sichtfeld des letzten Bildes, für die Umrechnung von Weltpunkten auf den Bildschirm. */
	public static float fov = 70F;

	public static boolean freelook;
	public static float lookYaw;
	public static float lookPitch;

	/** 0: aus, sonst die Helligkeit. */
	public static double brightness;
	/** -1: Zeit des Servers. */
	public static long time = -1L;
	/** Negativ: Wetter des Servers. */
	public static float rain = -1F;
	public static float thunder = -1F;

	public static float particleAmount = 1F;
	public static float particleSize = 1F;

	public static boolean itemPhysics;

	/** 1: normal, 0: ganz ohne Nebel. */
	public static float fogDistance = 1F;
	/** 0: Farbe von Minecraft. */
	public static int fogColor;

	/** 0: Aussehen von Minecraft. */
	public static int blockOutline;
	public static float blockOutlineWidth = 1F;

	/** Farbe getroffener Gegner, 0: das Rot von Minecraft. */
	public static int hitColor;

	public static boolean nametags;
	public static int nametagColor;
	public static boolean nametagHealth;
	public static boolean nametagOwn;

	/** Form des Navira-Logos, -1: ausgeschaltet. Die Bilder stehen in der Schrift „badge“. */
	public static int badge = -1;
	/** Ob auf der Form noch das weiße N liegt. */
	public static boolean badgeLetter;
	public static int badgeColor;
	public static boolean badgeAfter;
	public static boolean badgeTab;
	public static boolean badgeName;
	/** Ob man selbst ein Logo hat. */
	public static boolean badgeOwn;

	/** 0 normal, 1 niedriger, 2 ganz ohne. */
	public static int fire;
	public static boolean noPumpkin;
	public static boolean noTotem;
	public static boolean noToasts;
	public static boolean tabPing;
	/** Bilder je Sekunde, solange ein anderes Fenster vorn ist. 0: wie eingestellt. */
	public static int idleFps;
	/** Farbe von Freunden, 0: aus. */
	public static int friendColor;
	public static boolean friendHeart;
	/** Logo auch vor Nachrichten im Chat. */
	public static boolean badgeChat;
	/** Namen von Navira-Spielern: 0 wie sie sind, 1 in der Farbe des Logos, 2 als Verlauf. */
	public static int badgeNames;
	public static int badgeSecond;

	/** Das Wackeln der Kamera bei Schaden weglassen. */
	public static boolean noHurtCam;
	public static boolean hideScoreboard;
	public static boolean hideBossBar;

	public static boolean crosshair;
	/** Die Symbole aktiver Effekte oben rechts weglassen. */
	public static boolean hideEffects;

	public static int wings;
	public static float wingsSpeed = 1F;

	public static boolean chat;
	public static boolean chatTime;
	public static boolean chatMention;
	public static int chatHistory = 100;

	private Hooks() {
	}

	/** Mischt zwei Farben, {@code part} von 0 bis 1. */
	public static int blend(int from, int to, float part) {
		int red = Math.round((from >> 16 & 255) + ((to >> 16 & 255) - (from >> 16 & 255)) * part);
		int green = Math.round((from >> 8 & 255) + ((to >> 8 & 255) - (from >> 8 & 255)) * part);
		int blue = Math.round((from & 255) + ((to & 255) - (from & 255)) * part);
		return 0xFF000000 | red << 16 | green << 8 | blue;
	}

	/** Farbe des N auf dem Logo: weiß, auf sehr hellen Farben dunkel. */
	public static int letter(int argb) {
		return 0.3F * (argb >> 16 & 255) + 0.59F * (argb >> 8 & 255) + 0.11F * (argb & 255) > 205F ? 0xFF1B2233 : 0xFFFFFFFF;
	}

	/** Zählt eine Mausbewegung auf die freie Kamera statt auf den Spieler. */
	public static void look(double yaw, double pitch) {
		lookYaw += (float) yaw * 0.15F;
		lookPitch = Math.max(-90F, Math.min(90F, lookPitch + (float) pitch * 0.15F));
	}

	/** Sichtfeld mit Zoom. */
	public static float fov(float value) {
		if (zoom != zoomTarget) {
			long now = System.nanoTime();
			float seconds = Math.min(0.1F, (now - zoomed) / 1.0E9F);
			zoomed = now;
			zoom = zoomSmooth ? zoom + (zoomTarget - zoom) * (1F - (float) Math.exp(-16F * seconds)) : zoomTarget;

			if (Math.abs(zoom - zoomTarget) < 0.01F) {
				zoom = zoomTarget;
			}
		}

		fov = value / zoom;
		return fov;
	}

	public static boolean skipParticle() {
		return particleAmount < 1F && Math.random() >= particleAmount;
	}

	public static float fogStart(float value) {
		return fogDistance == 1F ? value : fogDistance <= 0F ? 1.0E8F : value * fogDistance;
	}

	public static float fogEnd(float value) {
		return fogDistance == 1F ? value : fogDistance <= 0F ? 1.1E8F : value * fogDistance;
	}
}
