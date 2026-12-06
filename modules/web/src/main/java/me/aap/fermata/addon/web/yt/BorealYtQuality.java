package me.aap.fermata.addon.web.yt;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Chooses the video quality to apply from the levels the YouTube player itself offers. The
 * remembered choice is "auto" (YouTube decides), "best" (the highest offered level) or one level
 * name such as "hd1080"; with a level that this video lacks, the highest lower one is used.
 */
final class BorealYtQuality {
	static final String AUTO = "auto";
	static final String BEST = "best";
	private static final Pattern LEVEL = Pattern.compile("[a-z][a-z0-9]{2,11}");
	private static final Pattern HD = Pattern.compile("hd(\\d{3,4})");

	private BorealYtQuality() {
	}

	/** A stored or page given level name, or null when it is not a plain level name. */
	@Nullable
	static String level(@Nullable String value) {
		if (value == null) return null;
		String v = value.trim();
		if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) v = v.substring(1, v.length() - 1);
		return LEVEL.matcher(v).matches() ? v : null;
	}

	/** The remembered choice; anything unreadable is "auto". */
	static String preference(@Nullable String stored) {
		String v = level(stored);
		return (v == null) ? AUTO : v;
	}

	/** Pixel height of a level, 0 for "auto" and unknown names. */
	static int rank(@Nullable String level) {
		if (level == null) return 0;
		Matcher m = HD.matcher(level);
		if (m.matches()) return Integer.parseInt(m.group(1));
		switch (level) {
			case "highres":
				return 4320;
			case "large":
				return 480;
			case "medium":
				return 360;
			case "small":
				return 240;
			case "tiny":
				return 144;
			default:
				return 0;
		}
	}

	/** The comma separated level list of a page report ("videoId level,level,..."), best first. */
	static List<String> levels(@Nullable String report) {
		List<String> out = new ArrayList<>();
		if (report == null) return out;
		int space = report.indexOf(' ');
		if (space < 0) return out;
		for (String part : report.substring(space + 1).split(",")) {
			String l = level(part);
			if ((l != null) && (rank(l) > 0) && !out.contains(l)) out.add(l);
		}
		out.sort((a, b) -> rank(b) - rank(a));
		return out;
	}

	@Nullable
	static String videoId(@Nullable String report) {
		if (report == null) return null;
		int space = report.indexOf(' ');
		String id = (space < 0) ? report : report.substring(0, space);
		return BorealYtText.isVideoId(id) ? id : null;
	}

	/**
	 * The level to set for the remembered choice, "auto" to hand the choice back to YouTube
	 * ({@code forced} tells that an earlier call set a fixed level), or null to leave things as they
	 * are.
	 */
	@Nullable
	static String pick(String preference, List<String> offered, boolean forced) {
		if (AUTO.equals(preference)) return forced ? AUTO : null;
		if (offered.isEmpty()) return null;
		if (BEST.equals(preference)) return offered.get(0);
		int wanted = rank(preference);
		if (wanted == 0) return null;
		for (String l : offered) {
			if (rank(l) <= wanted) return l;
		}
		return offered.get(offered.size() - 1);
	}

	/** What the player offers right now: the level in use and the fixed levels, best first. */
	record Offer(String current, List<String> levels) {
	}

	/** Reads the answer of the offer script ("current|level,level,..."); empty when unreadable. */
	static Offer offer(@Nullable String answer) {
		List<String> levels = new ArrayList<>();
		if (answer == null) return new Offer("", levels);
		String text = answer.replace("\"", "");
		int bar = text.indexOf('|');
		if (bar < 0) return new Offer("", levels);
		for (String part : text.substring(bar + 1).split(",")) {
			String l = level(part);
			if ((l != null) && (rank(l) > 0) && !levels.contains(l)) levels.add(l);
		}
		levels.sort((a, b) -> rank(b) - rank(a));
		String current = level(text.substring(0, bar));
		return new Offer((current == null) ? "" : current, levels);
	}

	/** A readable name such as "1080p" or "2160p (4K)". */
	static String label(String level) {
		int r = rank(level);
		if (r == 0) return level;
		if (level.equals("highres")) return "4320p (8K)";
		if (r >= 4320) return r + "p (8K)";
		if (r >= 2160) return r + "p (4K)";
		if (r >= 1440) return r + "p (2K)";
		return r + "p";
	}
}
