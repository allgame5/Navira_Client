package eu.codeflash.naviraclient;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Freunde aus NaviraSOCIALS. Beide Mods bleiben eigenständig: Ist die andere da, benutzt der Client ihre Verbindung, sonst
 * passiert hier nichts. Alles läuft im Spiel-Thread, wie in NaviraSOCIALS auch.
 */
public final class Social {
	enum Relation {
		NONE, FRIEND, SENT, RECEIVED
	}

	private static final String ENTRY = "eu/codeflash/navirasocials/mc/SocialsClient.class";
	private static final long REFRESH_NANOS = 1_000_000_000L;

	private static Object client;
	/** Erst NaviraSOCIALS 1.9.0 weiß, wer sonst noch dabei ist. */
	private static Method users;
	private static Set<UUID> exampleUsers;
	private static boolean broken;
	private static boolean found;
	private static long refreshed;
	private static boolean ready;
	private static Set<String> friends = Set.of();
	private static Set<String> sent = Set.of();
	/** Name und Kennung offener Anfragen an mich. */
	private static Map<String, String> received = Map.of();

	private Social() {
	}

	/** Ob NaviraSOCIALS installiert ist und sich ansprechen lässt. */
	public static boolean installed() {
		refresh();
		return found;
	}

	/** Angemeldet und mit dem Server verbunden. */
	static boolean ready() {
		refresh();
		return ready;
	}

	static Relation of(String name) {
		refresh();
		return friends.contains(name) ? Relation.FRIEND : received.containsKey(name) ? Relation.RECEIVED : sent.contains(name) ? Relation.SENT : Relation.NONE;
	}

	/** Schnell genug für jedes Bild. */
	public static boolean friend(String name) {
		refresh();
		return !friends.isEmpty() && friends.contains(name);
	}

	/** Ob sich überhaupt herausfinden lässt, wer NaviraSOCIALS benutzt. */
	static boolean looksUp() {
		refresh();
		return users != null || exampleUsers != null;
	}

	/** Wer davon NaviraSOCIALS benutzt. Neue Spieler stehen erst nach der Antwort des Servers drin, also regelmäßig aufrufen. */
	@SuppressWarnings("unchecked")
	static Set<UUID> users(Collection<UUID> players) {
		if (exampleUsers != null) {
			return exampleUsers;
		}

		if (!ready() || users == null || players.isEmpty()) {
			return Set.of();
		}

		try {
			return (Set<UUID>) users.invoke(client, players);
		} catch (ReflectiveOperationException | RuntimeException e) {
			System.err.println("[Navira Client] NaviraSOCIALS sagt nicht, wer es benutzt: " + e);
			users = null;
			return Set.of();
		}
	}

	/** Lohnt sich bei diesem Spieler eine Anfrage? */
	static boolean reachable(Game.Target player) {
		return player.uuid != null && (Link.usesNavira(player.uuid) || of(player.name) != Relation.NONE || users(java.util.List.of(player.uuid)).contains(player.uuid));
	}

	/** Namen, die auf meine Antwort warten. */
	static Set<String> waiting() {
		refresh();
		return received.keySet();
	}

	static int count() {
		refresh();
		return friends.size();
	}

	/** Schickt eine Anfrage oder nimmt die des anderen an. Der Hinweis zum Ergebnis kommt danach von NaviraSOCIALS. */
	static void add(String name) {
		refreshed = 0L;
		refresh();
		String title = T.t("Freundschaftsanfrage", "Friend request");

		if (!found) {
			Notifications.show(Icon.USERS, title, T.t("Dafür brauchst du NaviraSOCIALS", "This needs NaviraSOCIALS"), Ui.YELLOW);
			return;
		}

		if (!ready) {
			Notifications.show(Icon.USERS, title, T.t("NaviraSOCIALS ist nicht verbunden", "NaviraSOCIALS is not connected"), Ui.YELLOW);
			return;
		}

		switch (of(name)) {
			case FRIEND -> Notifications.show(Icon.USERS, name, T.t("Ihr seid schon befreundet", "You are already friends"), Ui.GREEN);
			case SENT -> Notifications.show(Icon.USERS, name, T.t("Die Anfrage läuft schon", "The request is already pending"), Ui.YELLOW);
			case RECEIVED -> {
				if (call("accept", received.get(name))) {
					Notifications.show(Icon.USERS, name, T.t("Anfrage angenommen", "Request accepted"), Ui.GREEN);
				}
			}
			default -> {
				if (call("addFriend", name)) {
					Notifications.show(Icon.USERS, name, T.t("Anfrage wird geschickt", "Sending request"), Theme.current().bright);
				}
			}
		}

		refreshed = 0L;
	}

	private static boolean call(String method, String argument) {
		try {
			client.getClass().getMethod(method, String.class).invoke(client, argument);
			return true;
		} catch (ReflectiveOperationException | RuntimeException e) {
			fail(e);
			return false;
		}
	}

	private static void fail(Exception e) {
		// Eine andere Version von NaviraSOCIALS kann anders aufgebaut sein. Dann bleibt diese Funktion aus, der Rest läuft.
		System.err.println("[Navira Client] NaviraSOCIALS lässt sich nicht ansprechen: " + e);
		broken = true;
		found = ready = false;
		friends = sent = Set.of();
		received = Map.of();
	}

	private static void refresh() {
		long now = System.nanoTime();

		if (broken || refreshed != 0L && now - refreshed < REFRESH_NANOS) {
			return;
		}

		refreshed = now;

		try {
			if (client == null) {
				if (Social.class.getClassLoader().getResource(ENTRY) == null) {
					return;
				}

				Object entry = read(Class.forName("eu.codeflash.navirasocials.mc.SocialsClient"), null, "instance");
				Object socials = entry == null ? null : read(entry.getClass(), entry, "socials");

				// Beim Start ist NaviraSOCIALS vielleicht noch nicht so weit.
				if (socials == null) {
					return;
				}

				client = read(socials.getClass(), socials, "client");

				try {
					users = client.getClass().getMethod("users", Collection.class);
				} catch (NoSuchMethodException e) {
					users = null;
				}
			}

			found = true;
			ready = "READY".equals(String.valueOf(read(client.getClass(), client, "state")));
			friends = names("friends").keySet();
			sent = names("outgoing").keySet();
			received = names("incoming");
		} catch (ReflectiveOperationException | RuntimeException e) {
			fail(e);
		}
	}

	private static Map<String, String> names(String list) throws ReflectiveOperationException {
		Map<String, String> names = new HashMap<>();

		for (Object friend : (List<?>) read(client.getClass(), client, list)) {
			names.put(String.valueOf(read(friend.getClass(), friend, "name")), String.valueOf(read(friend.getClass(), friend, "id")));
		}

		return names;
	}

	private static Object read(Class<?> type, Object from, String name) throws ReflectiveOperationException {
		Field field = type.getDeclaredField(name);
		field.setAccessible(true);
		return field.get(from);
	}

	/** Für Vorschau und Test ohne NaviraSOCIALS. */
	static void example(Set<String> friendNames, Set<String> sentNames, Map<String, String> receivedNames, Set<UUID> userIds) {
		exampleUsers = userIds;
		broken = true;
		found = ready = true;
		friends = new HashSet<>(friendNames);
		sent = sentNames;
		received = receivedNames;
	}
}
