package eu.codeflash.naviraclient;

import java.util.Map;

import eu.codeflash.naviracore.NaviraCore;
import eu.codeflash.naviracore.SettingsFile;

/** Einstellungen über NaviraCORE. Wird nur geladen, wenn die Core-Mod da ist, siehe {@link Link}. */
record CoreStore(SettingsFile file) implements Link.Store {
	static Link.Store settings() {
		return new CoreStore(NaviraCore.settings("naviraclient"));
	}

	static Link.Store design() {
		return new CoreStore(NaviraCore.design());
	}

	@Override
	public boolean refresh() {
		return this.file.refresh();
	}

	@Override
	public void put(Map<String, ?> values) {
		this.file.put(values);
	}

	@Override
	public boolean flag(String key, boolean fallback) {
		return this.file.flag(key, fallback);
	}

	@Override
	public int number(String key, int fallback) {
		return this.file.number(key, fallback);
	}

	@Override
	public String text(String key, String fallback) {
		return this.file.text(key, fallback);
	}
}
