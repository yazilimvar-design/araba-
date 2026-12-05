package me.aap.fermata.assistant;

import androidx.annotation.Nullable;

import me.aap.fermata.ui.voice.VoiceIntent;

/** Offline Turkish replies. Needs no network or key. */
public final class AssistantReplies {
	private final boolean friendly;
	private final String user;

	public AssistantReplies(boolean friendly, @Nullable String userName) {
		this.friendly = friendly;
		this.user = (userName == null) ? "" : userName.trim();
	}

	private String say(String shortText, String longText) {
		if (!friendly) return shortText;
		return longText.replace("{ad}", user.isEmpty() ? "" : " " + user);
	}

	public String wake() {
		return say("Efendim?", "Efendim{ad}, nasıl yardımcı olayım?");
	}

	public String goodbye() {
		return say("Tamam.", "Tamamdır{ad}. Bir şey lazım olursa seslenmen yeter, iyi yolculuklar.");
	}

	public String notUnderstood() {
		return say("Anlayamadım, tekrar söyler misin?",
				"Kusura bakma{ad}, bunu tam anlayamadım. Bir daha söyler misin?");
	}

	public String thinking() {
		return "Düşünüyorum…";
	}

	/** The reply for a command the app understood and started; null when silence is better. */
	@Nullable
	public String done(@Nullable VoiceIntent intent) {
		if (intent == null) return say("Tamam.", "Tamam{ad}, hemen hallediyorum.");
		switch (intent.getKind()) {
			case PLAYBACK -> {
				VoiceIntent.PlaybackAction a = intent.getPlaybackAction();
				if (a == null) return null;
				return switch (a) {
					case PLAY -> say("Devam.", "Tamam{ad}, devam ediyorum. İyi dinlemeler.");
					case PAUSE -> say("Duraklattım.",
							"Duraklattım{ad}. Devam etmek istediğinde söylemen yeterli.");
					case STOP -> say("Durdurdum.", "Tamam{ad}, durdurdum.");
					case NEXT -> say("Sonraki.", "Hemen sonrakine geçiyorum{ad}.");
					case PREVIOUS -> say("Önceki.", "Tamam{ad}, bir öncekine dönüyorum.");
					case PLAY_FAVORITES -> say("Favoriler.",
							"Favorilerini açıyorum{ad}. Keyfini çıkar.");
					case BACK, OPEN_CURRENT -> null;
				};
			}
			case ADDON_SEARCH -> {
				String q = intent.getQuery();
				return say("Arıyorum.", "Tabii{ad}, " + q + " için hemen bakıyorum. Bir saniye.");
			}
			case OPEN_ADDON, OPEN_SECTION -> {
				return say("Açıyorum.", "Tabii{ad}, hemen açıyorum.");
			}
			// Talking over a volume change would hide its effect.
			case VOLUME, SELECTION -> {
				return null;
			}
			case SETTING -> {
				return say("Ayarladım.", "Tamam{ad}, istediğin gibi ayarladım.");
			}
		}
		return null;
	}
}
