package me.aap.fermata.addon.web.yt;

import androidx.annotation.Nullable;

/**
 * Reads the answer of the page self check. YouTube may change its markup or player API at any
 * time; the check tells which Boreal controls can no longer be trusted, so that they are hidden
 * instead of failing. Reasons are fixed words, never page content.
 */
final class BorealYtHealth {
	static final String OK = "ok";
	static final String NO_PLAYER = "no_player";
	static final String NO_API = "no_api";
	static final String NO_LINKS = "no_links";

	private final String reason;
	private final int count;

	private BorealYtHealth(String reason, int count) {
		this.reason = reason;
		this.count = count;
	}

	/** Parses "kind=watch,player=1,video=1,api=1,links=0"; unreadable input counts as healthy. */
	static BorealYtHealth parse(@Nullable String report) {
		if (report == null) return new BorealYtHealth(OK, 0);
		String text = report.replace("\"", "");
		String kind = field(text, "kind");
		int links = number(field(text, "links"));
		if ("watch".equals(kind)) {
			if (!"1".equals(field(text, "player")) || !"1".equals(field(text, "video"))) {
				return new BorealYtHealth(NO_PLAYER, 0);
			}
			if (!"1".equals(field(text, "api"))) return new BorealYtHealth(NO_API, 0);
			return new BorealYtHealth(OK, 0);
		}
		if ("list".equals(kind) && links == 0) return new BorealYtHealth(NO_LINKS, 0);
		return new BorealYtHealth(OK, links);
	}

	boolean ok() {
		return OK.equals(reason);
	}

	String reason() {
		return reason;
	}

	int count() {
		return count;
	}

	/** Quality and subtitle controls need the player API. */
	boolean playerApiUsable() {
		return !NO_API.equals(reason);
	}

	private static String field(String text, String key) {
		for (String part : text.split(",")) {
			int eq = part.indexOf('=');
			if (eq > 0 && part.substring(0, eq).trim().equals(key)) return part.substring(eq + 1).trim();
		}
		return "";
	}

	private static int number(String value) {
		try {
			return Integer.parseInt(value);
		} catch (NumberFormatException ex) {
			return 0;
		}
	}
}
