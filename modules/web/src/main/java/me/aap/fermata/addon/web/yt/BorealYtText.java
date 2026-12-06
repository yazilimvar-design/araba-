package me.aap.fermata.addon.web.yt;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Small pure helpers of the Boreal YouTube screen. */
final class BorealYtText {
	static final String HOME_URL = "https://m.youtube.com/";
	static final int MAX_SEARCHES = 6;
	static final float[] SPEEDS = {0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f};
	private static final Pattern VIDEO_ID = Pattern.compile("[A-Za-z0-9_-]{6,32}");
	private static final Pattern LANGUAGE = Pattern.compile("[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})*");

	private BorealYtText() {
	}

	static boolean isVideoId(@Nullable String id) {
		return (id != null) && VIDEO_ID.matcher(id).matches();
	}

	static boolean isLanguageCode(@Nullable String code) {
		return (code != null) && LANGUAGE.matcher(code).matches();
	}

	@NonNull
	static String cleanTitle(@Nullable String title, @NonNull String fallback) {
		if (title == null) return fallback;
		String t = title.replaceAll("\\s+", " ").trim();
		if (t.endsWith(" - YouTube")) t = t.substring(0, t.length() - 10).trim();
		if (t.isEmpty()) return fallback;
		return (t.length() > BorealYtQueue.MAX_TITLE) ? t.substring(0, BorealYtQueue.MAX_TITLE) : t;
	}

	/** The base64 part of a small JPEG data address, or null for anything else. */
	@Nullable
	static String dataUrlPayload(@Nullable String value) {
		String head = "data:image/jpeg;base64,";
		if ((value == null) || !value.startsWith(head) || (value.length() > 200_000)) return null;
		String payload = value.substring(head.length());
		return payload.matches("[A-Za-z0-9+/=]+") ? payload : null;
	}

	static String watchUrl(String videoId) {
		return "https://m.youtube.com/watch?v=" + videoId;
	}

	static String searchUrl(String query) {
		try {
			return "https://m.youtube.com/results?search_query=" +
					URLEncoder.encode(query.trim(), "UTF-8");
		} catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}

	/** Recent searches, newest first, one per line. */
	@NonNull
	static List<String> searches(@Nullable String stored) {
		List<String> list = new ArrayList<>();
		if (stored == null) return list;
		for (String line : stored.split("\n")) {
			if (!line.isBlank() && (list.size() < MAX_SEARCHES)) list.add(line);
		}
		return list;
	}

	@NonNull
	static String addSearch(@Nullable String stored, @Nullable String query) {
		List<String> list = searches(stored);
		String q = (query == null) ? "" : query.replaceAll("\\s+", " ").trim();
		if (!q.isEmpty()) {
			list.removeIf(q::equalsIgnoreCase);
			list.add(0, q);
		}
		while (list.size() > MAX_SEARCHES) list.remove(list.size() - 1);
		return String.join("\n", list);
	}

	/** A supported playback speed; anything unreadable or unknown is normal speed. */
	static float speed(@Nullable String stored) {
		if (stored == null) return 1f;
		try {
			float value = Float.parseFloat(stored);
			for (float s : SPEEDS) {
				if (Math.abs(s - value) < 0.001f) return s;
			}
		} catch (NumberFormatException ignored) {
		}
		return 1f;
	}

	static String speedLabel(float speed) {
		String s = Float.toString(speed);
		if (s.endsWith(".0")) s = s.substring(0, s.length() - 2);
		return s + "×";
	}
}
