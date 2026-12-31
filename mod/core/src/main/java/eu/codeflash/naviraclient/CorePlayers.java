package eu.codeflash.naviraclient;

import java.util.UUID;

import eu.codeflash.naviracore.NaviraCore;

/** Navira-Spieler über NaviraCORE ab 1.1.0. Wird nur geladen, wenn es sie dort gibt, siehe {@link Link}. */
final class CorePlayers implements Link.Players {
	static Link.Players create() {
		return new CorePlayers();
	}

	@Override
	public boolean contains(UUID player) {
		return NaviraCore.players().contains(player);
	}

	@Override
	public void watch(boolean show) {
		NaviraCore.players().watch(show);
	}

	@Override
	public void stop() {
		NaviraCore.players().stop();
	}
}
