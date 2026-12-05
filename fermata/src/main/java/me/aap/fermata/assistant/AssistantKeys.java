package me.aap.fermata.assistant;

import android.content.Context;

import me.aap.fermata.security.SecurePreferenceStore;

/** The user's own Gemini API key, kept encrypted on the device. The app ships with no key. */
public final class AssistantKeys {
	private static final String STORE = "assistant_secrets";
	private static final String GEMINI = "gemini_key";

	private AssistantKeys() {
	}

	public static String get(Context ctx) {
		SecurePreferenceStore s = SecurePreferenceStore.open(ctx, STORE);
		String key = (s == null) ? null : s.getString(GEMINI);
		return (key == null) ? "" : key;
	}

	/** Stores the key, or removes it when blank. Returns false if secure storage failed. */
	public static boolean set(Context ctx, String key) {
		SecurePreferenceStore s = SecurePreferenceStore.open(ctx, STORE);
		if (s == null) return false;
		String k = key.replaceAll("\\s", "");
		if (k.isEmpty()) s.remove(GEMINI);
		else s.putString(GEMINI, k);
		return true;
	}
}
