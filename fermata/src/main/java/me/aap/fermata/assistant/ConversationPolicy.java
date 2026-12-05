package me.aap.fermata.assistant;

import androidx.annotation.Nullable;

import java.util.Set;

/** Decides when the assistant keeps listening and which phrases steer the conversation. */
public final class ConversationPolicy {
	/** Automatic follow-ups in one AI conversation before the user has to call again. */
	public static final int MAX_AI_FOLLOW_UPS = 6;
	/** Without AI the assistant asks "say that again?" only once. */
	public static final int MAX_OFFLINE_FOLLOW_UPS = 1;

	private static final Set<String> END = Set.of("hayır", "yok", "yok teşekkürler",
			"hayır teşekkürler", "teşekkürler", "teşekkür ederim", "sağ ol", "sağol", "boşver",
			"boş ver", "vazgeçtim", "gerek yok", "tamam bu kadar", "bu kadar", "iptal");
	private static final Set<String> LIVE = Set.of("canlı sohbet", "canlı sohbet aç",
			"canlı sohbeti aç", "canlı sohbet başlat", "canlı sohbeti başlat", "sohbet edelim",
			"hadi sohbet edelim", "biraz sohbet edelim");

	private ConversationPolicy() {
	}

	/** True when the reply ends by asking the user something. */
	public static boolean isQuestion(@Nullable String reply) {
		if (reply == null) return false;
		return reply.replaceAll("[\\s\"'”’)*_\\p{So}\\p{Cs}\\x{FE0F}]+$", "").endsWith("?");
	}

	public static boolean shouldListenAgain(@Nullable String reply, int followUps, int max) {
		return (followUps < max) && isQuestion(reply);
	}

	public static boolean isEndOfConversation(@Nullable String phrase) {
		return END.contains(WakeWord.normalize(phrase));
	}

	public static boolean isLiveRequest(@Nullable String phrase) {
		return LIVE.contains(WakeWord.normalize(phrase));
	}
}
