package eu.codeflash.naviraclient;

import java.nio.file.Path;

/** Alles, was der Kern von Minecraft wissen oder auslösen will. Kommt ohne Minecraft-Klassen aus. */
public interface Game {
	int HEAD = 0, CHEST = 1, LEGS = 2, FEET = 3, MAIN_HAND = 4, OFF_HAND = 5;
	int FORWARD = 0, LEFT = 1, BACK = 2, RIGHT = 3, JUMP = 4, SNEAK = 5, ATTACK = 6, USE = 7, SPRINT = 8;
	/** Plätze im Inventar: {@code INVENTORY + Nummer}, 0 bis 8 ist die Hotbar. */
	int INVENTORY = 100;

	/** Ein Effekt für die Anzeige. */
	final class Effect {
		public String id = "", name = "";
		public int level, ticks, color;
	}

	/** Ein Lebewesen, soweit der Client es kennt. Wird wiederverwendet, damit nichts neu angelegt werden muss. */
	final class Target {
		public int id, hurtTime, armor;
		public java.util.UUID uuid;
		public String name = "";
		public float health, maxHealth, distance, height;
		public double x, y, z;
		public boolean dead, player;
		/** Textur der Haut für den Kopf, leer bei allen, die kein Spieler sind. */
		public String skin = "";
	}

	/** Ein Spieler aus der Spielerliste des Servers. */
	final class Online {
		public String name = "", skin = "";
		public int ping;
		public java.util.UUID id;
		/** Spielt mit Navira Client, benutzt NaviraSOCIALS. */
		public boolean navira, socials;
	}

	// Text und Bild
	Object text(String text, Type type);

	int width(Object text);

	int guiWidth();

	int guiHeight();

	double guiScale();

	/** Lädt ein Bild hoch und gibt den Namen für {@link Gfx#part} zurück. Nur aus dem Spiel-Thread. */
	String upload(int[] argb, int width, int height);

	void release(String texture);

	// Zustand
	boolean german();

	boolean inWorld();

	boolean screenOpen();

	/** F1 oder F3: dann bleibt das HUD weg. */
	boolean hudHidden();

	int fps();

	int ping();

	String playerName();

	/** Adresse des Servers, leer im Einzelspieler und im Menü. */
	String serverAddress();

	/** Hält der Spieler gerade die Spielerliste offen? */
	boolean playerList();

	/** Name der Einzelspielerwelt, sonst leer. */
	String worldName();

	String dimension();

	/** Name des Bioms in der Sprache des Spiels. */
	String biome();

	/** Tageszeit der Welt in Ticks, ein Tag hat 24000. */
	long dayTime();

	/** Licht von Blöcken am Standort, 0 bis 15. Bei 0 können Monster entstehen. */
	int light();

	/** 0 bis 20, zwei Punkte sind eine Keule. */
	int food();

	float saturation();

	int level();

	/** Fortschritt bis zum nächsten Level, 0 bis 1. */
	float experience();

	/** Spieler auf dem Server, -1 im Einzelspieler. */
	int players();

	/** Textur der eigenen Haut, leer außerhalb einer Welt. */
	String skin();

	/** Alle anderen Spieler auf dem Server, nach Namen sortiert. */
	java.util.List<Online> online();

	/** Der Spieler, auf den man schaut, auch von weiter weg, aber nie durch Wände. */
	boolean lookingAt(Target out, double range);

	/** 0 klar, 1 Regen, 2 Gewitter. */
	int weather();

	/** Eingeschaltete Ressourcenpakete, mit Komma getrennt. */
	String packs();

	boolean gliding();

	/** Anvisierter Block, leer ohne Block. */
	String blockId();

	String blockName();

	/** Tempo in Blöcken je Sekunde, Sprunghöhe in Blöcken und Leben des Reittiers oder anvisierten Pferds. */
	boolean horse(double[] out);

	/** Gezündetes TNT: je drei Koordinaten in {@code places}, Ticks bis zur Explosion in {@code fuses}. */
	int tnt(double[] places, int[] fuses);

	/** Rest der Abklingzeit eines Gegenstands, 0 bis 1. */
	float cooldown(int slot);

	/** Wie weit Bogen gespannt oder Essen gegessen ist, 0 bis 1, negativ: nichts davon. */
	float using();

	void hitboxes(boolean on);

	double x();

	double y();

	double z();

	float yaw();

	float pitch();

	float health();

	int hurtTime();

	float attackCooldown();

	double reach();

	/** Ob Minecraft jetzt ein Fadenkreuz zeigen würde. */
	boolean crosshair();

	boolean held(int action);

	/** Hält {@link #SPRINT} oder {@link #SNEAK} gedrückt oder lässt die Taste los. */
	void hold(int action, boolean down);

	/** Wiederbeleben, wie der Knopf nach dem Tod. */
	void respawn();

	// Gegenstände und Effekte
	boolean hasItem(int slot);

	int itemDamage(int slot);

	int itemMaxDamage(int slot);

	String itemId(int slot);

	String itemName(int slot);

	int itemCount(int slot);

	int countItem(String id);

	int countArrows();

	boolean itemExists(String id);

	/** Füllt {@code out} und gibt die Anzahl zurück. */
	int effects(Effect[] out);

	// Andere Lebewesen
	boolean aimedAt(Target out);

	boolean entity(int id, Target out);

	// Kamera des letzten Bildes
	double cameraX();

	double cameraY();

	double cameraZ();

	float cameraYaw();

	float cameraPitch();

	// Aktionen
	void sound(String id, float volume, float pitch);

	void sendChat(String message);

	void sendCommand(String command);

	/** Nachricht, die nur der Spieler selbst sieht. */
	void tell(String message);

	void show(View view);

	void closeScreen();

	void connect(String address);

	/** Kamera hinter den Spieler ({@code true}) oder zurück zur vorigen Ansicht. */
	void thirdPerson(boolean on);

	// Tasten, benannt wie in der options.txt, etwa „key.keyboard.r“
	String keyLabel(String key);

	String keyConflict(String key);

	/** Taste, die das Menü öffnet. Sie steht in den Tasteneinstellungen von Minecraft. */
	String menuKey();

	void setMenuKey(String key);

	String clipboard();

	void setClipboard(String text);

	Path gameDir();

	void openFile(Path file);
}
