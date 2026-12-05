package me.aap.fermata.assistant;

import me.aap.fermata.FermataApplication;
import me.aap.fermata.auto.WelcomeGreeting;
import me.aap.fermata.auto.WelcomeGreetingPolicy;
import me.aap.utils.function.BooleanSupplier;
import me.aap.utils.function.IntSupplier;
import me.aap.utils.function.Supplier;
import me.aap.utils.pref.PreferenceStore;
import me.aap.utils.pref.PreferenceStore.Pref;

/** App-wide assistant settings. The API key is not here: see {@link AssistantKeys}. */
public final class AssistantPrefs {
	public static final Pref<BooleanSupplier> ENABLED =
			Pref.b("ASSISTANT_ENABLED", true).withInheritance(false);
	public static final Pref<Supplier<String>> NAME =
			Pref.s("ASSISTANT_NAME", WakeWord.DEFAULT_NAME).withInheritance(false);
	public static final Pref<BooleanSupplier> WAKE =
			Pref.b("ASSISTANT_WAKE", false).withInheritance(false);
	public static final Pref<IntSupplier> MIC_SENSITIVITY =
			Pref.i("ASSISTANT_MIC_SENSITIVITY", WakeWord.SENSITIVITY_NORMAL).withInheritance(false);
	public static final Pref<BooleanSupplier> SPEAK =
			Pref.b("ASSISTANT_SPEAK", true).withInheritance(false);
	public static final Pref<BooleanSupplier> FRIENDLY =
			Pref.b("ASSISTANT_FRIENDLY", true).withInheritance(false);
	/** Phone text-to-speech tone: 0 normal, 1 deeper, 2 brighter. */
	public static final Pref<IntSupplier> TTS_TONE =
			Pref.i("ASSISTANT_TTS_TONE", 0).withInheritance(false);
	public static final Pref<BooleanSupplier> AI =
			Pref.b("ASSISTANT_AI", false).withInheritance(false);
	/** Google Search grounding for text answers; may be billed to the user's key. */
	public static final Pref<BooleanSupplier> SEARCH =
			Pref.b("ASSISTANT_SEARCH", false).withInheritance(false);
	public static final Pref<Supplier<String>> TEXT_MODEL =
			Pref.s("ASSISTANT_TEXT_MODEL", GeminiText.DEFAULT_MODEL).withInheritance(false);
	public static final Pref<Supplier<String>> LIVE_MODEL =
			Pref.s("ASSISTANT_LIVE_MODEL", GeminiLive.DEFAULT_MODEL).withInheritance(false);
	public static final Pref<IntSupplier> LIVE_VOICE =
			Pref.i("ASSISTANT_LIVE_VOICE", 0).withInheritance(false);
	/** Order matches R.string.assistant_voice_*. */
	private static final String[] LIVE_VOICES = {"Puck", "Charon", "Kore", "Fenrir", "Aoede", "Zephyr"};

	private AssistantPrefs() {
	}

	public static PreferenceStore store() {
		return FermataApplication.get().getPreferenceStore();
	}

	/** The user's own name, shared with the welcome greeting. */
	public static String userName() {
		return WelcomeGreetingPolicy.cleanName(store().getStringPref(WelcomeGreeting.NAME));
	}

	public static String liveVoice() {
		int i = store().getIntPref(LIVE_VOICE);
		return LIVE_VOICES[((i < 0) || (i >= LIVE_VOICES.length)) ? 0 : i];
	}

	public static String model(Pref<Supplier<String>> pref, String fallback) {
		String m = store().getStringPref(pref).trim();
		return m.matches("[A-Za-z0-9._-]{3,80}") ? m : fallback;
	}

	public static String systemPrompt(String assistantName, String userName) {
		return "Sen " + assistantName + " adlı, araçta kullanılan Türkçe bir sesli asistansın. " +
				"Samimi, sıcak ve saygılı konuş. Cevapların doğal Türkçe, genellikle iki ile dört " +
				"cümle olsun; düz metin yaz, liste, işaret ve emoji kullanma. Kullanıcıdan bilgi " +
				"gerekiyorsa cevabını tek bir soruyla bitir, gerekmiyorsa soruyla bitirme. " +
				"Sürücünün dikkatini dağıtacak şeyler isteme. Bilmediğin güncel bilgiyi uydurma. " +
				"Çeviri istenirse çeviriyi doğrudan söyle. Klima, cam, kapı gibi araç " +
				"donanımlarını kontrol edemezsin; yaptığını asla iddia etme." +
				(userName.isEmpty() ? "" : " Kullanıcının adı " + userName + ".");
	}
}
