package me.aap.fermata.addon.web;

import androidx.annotation.Nullable;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Sites often push "open in app" links (intent:, market:, ...) that a WebView can only turn into an
 * error page. The browser stays on the web: it never starts another app, and follows only the
 * https fallback that an intent link itself offers.
 */
final class WebSchemePolicy {
	private static final String FALLBACK = "S.browser_fallback_url=";

	private WebSchemePolicy() {
	}

	static boolean isWebUrl(String url) {
		int colon = url.indexOf(':');
		if (colon <= 0) return true;
		return switch (url.substring(0, colon).toLowerCase(Locale.ROOT)) {
			case "http", "https", "about", "data", "blob", "javascript", "file", "content" -> true;
			default -> false;
		};
	}

	@Nullable
	static String fallbackUrl(String url) {
		if (!url.startsWith("intent:")) return null;
		int start = url.indexOf("#Intent;");
		if (start < 0) return null;
		for (String part : url.substring(start).split(";")) {
			if (!part.startsWith(FALLBACK)) continue;
			try {
				String fallback = URLDecoder.decode(part.substring(FALLBACK.length()),
						StandardCharsets.UTF_8.name());
				return fallback.startsWith("https://") ? fallback : null;
			} catch (java.io.UnsupportedEncodingException | IllegalArgumentException ex) {
				return null;
			}
		}
		return null;
	}
}
