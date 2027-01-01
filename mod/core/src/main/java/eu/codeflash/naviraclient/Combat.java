package eu.codeflash.naviraclient;

import java.util.List;

/** Verfolgt den zuletzt angegriffenen Gegner. Mehrere Funktionen teilen sich das Ergebnis. */
final class Combat {
	/** Wird benachrichtigt, wenn ein Treffer angekommen ist. */
	interface Listener {
		default void hit(Game.Target target) {
		}

		default void damage(Game.Target target, float amount) {
		}

		default void killed(Game.Target target) {
		}
	}

	private static final int COMBO_TICKS = 60;
	private static final Listener[] NONE = {};

	private static final Game.Target TARGET = new Game.Target();
	private static Listener[] listeners = NONE;
	private static boolean needed;
	private static int last = -1;
	private static int sinceAttack;
	private static int sinceHit;
	private static int hurtBefore;
	private static int ownHurtBefore;
	private static float healthBefore;

	static int combo;
	/** Schläge auf Lebewesen seit dem Spielstart. */
	static int attacks;
	/** Entfernung des letzten Schlags, negativ ohne Schlag. */
	static double reach = -1.0;
	static int sinceReach;

	private Combat() {
	}

	static void wanted(List<Module> enabled) {
		listeners = enabled.stream().filter(Listener.class::isInstance).map(Listener.class::cast).toArray(Listener[]::new);
		needed = listeners.length > 0;
	}

	/** Für die Fehlersuche im automatischen Test. */
	static String describe() {
		return "Ziel " + last + ", seit Angriff " + sinceAttack + ", seit Treffer " + sinceHit + ", Entfernung " + reach + ", hurt " + hurtBefore + ", Leben " + healthBefore;
	}

	static void reset() {
		last = -1;
		combo = 0;
		reach = -1.0;
	}

	static void attacked(int entity, double distance) {
		if (!needed) {
			return;
		}

		attacks++;
		reach = distance;
		sinceReach = 0;
		sinceAttack = 0;

		if (entity != last) {
			if (!Client.game().entity(entity, TARGET)) {
				return;
			}

			last = entity;
			combo = 0;
			hurtBefore = TARGET.hurtTime;
			healthBefore = TARGET.health;
		}
	}

	static void tick() {
		if (!needed) {
			return;
		}

		sinceReach++;
		int ownHurt = Client.game().hurtTime();

		if (ownHurt > ownHurtBefore || ++sinceHit > COMBO_TICKS) {
			combo = 0;
		}

		ownHurtBefore = ownHurt;

		if (last < 0) {
			return;
		}

		if (!Client.game().entity(last, TARGET)) {
			last = -1;
			return;
		}

		sinceAttack++;

		// Erst wenn der Gegner zusammenzuckt, hat der Server den Treffer bestätigt.
		if (TARGET.hurtTime > hurtBefore && sinceAttack <= 20) {
			combo++;
			sinceHit = 0;

			for (Listener listener : listeners) {
				listener.hit(TARGET);
			}
		}

		if (TARGET.health < healthBefore && sinceAttack <= 30) {
			for (Listener listener : listeners) {
				listener.damage(TARGET, healthBefore - TARGET.health);
			}
		}

		hurtBefore = TARGET.hurtTime;
		healthBefore = TARGET.health;

		if (TARGET.dead) {
			last = -1;

			if (sinceAttack <= 60) {
				for (Listener listener : listeners) {
					listener.killed(TARGET);
				}
			}
		}
	}
}
