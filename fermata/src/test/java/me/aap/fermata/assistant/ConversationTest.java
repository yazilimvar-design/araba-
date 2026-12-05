package me.aap.fermata.assistant;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import me.aap.fermata.ui.voice.VoiceIntent;

public class ConversationTest {
	@Test
	public void listensAgainOnlyAfterAQuestionAndWithinTheLimit() {
		assertTrue(ConversationPolicy.shouldListenAgain("Hangi kanalı açayım?", 0, 1));
		assertTrue(ConversationPolicy.isQuestion("Hazır mısın? 🙂 "));
		assertTrue(ConversationPolicy.isQuestion("Dedin ki \"nasılsın?\""));
		assertFalse(ConversationPolicy.shouldListenAgain("Tamam, açıyorum.", 0, 1));
		assertFalse(ConversationPolicy.shouldListenAgain("Neden? Çünkü yağmur var.", 0, 1));
		assertFalse(ConversationPolicy.shouldListenAgain("Hangisi?", 1, 1));
		assertFalse(ConversationPolicy.isQuestion(null));
	}

	@Test
	public void steeringPhrases() {
		assertTrue(ConversationPolicy.isEndOfConversation("Teşekkürler."));
		assertFalse(ConversationPolicy.isEndOfConversation("radyoyu kapat"));
		assertTrue(ConversationPolicy.isLiveRequest("Sohbet edelim"));
		assertFalse(ConversationPolicy.isLiveRequest("sohbet radyosu aç"));
	}

	@Test
	public void offlineReplies() {
		AssistantReplies friendly = new AssistantReplies(true, "Ali");
		AssistantReplies brief = new AssistantReplies(false, "");
		assertTrue(ConversationPolicy.isQuestion(friendly.wake()));
		assertTrue(ConversationPolicy.isQuestion(friendly.notUnderstood()));
		assertTrue(ConversationPolicy.isQuestion(brief.notUnderstood()));
		assertFalse(ConversationPolicy.isQuestion(friendly.goodbye()));
		VoiceIntent next = VoiceIntent.playback(VoiceIntent.PlaybackAction.NEXT);
		assertTrue(friendly.done(next).contains(" Ali"));
		assertFalse(friendly.done(next).contains("{"));
		assertEquals("Sonraki.", brief.done(next));
		assertNull(friendly.done(VoiceIntent.volume(VoiceIntent.VolumeAction.UP)));
	}
}
