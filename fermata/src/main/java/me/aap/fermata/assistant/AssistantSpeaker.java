package me.aap.fermata.assistant;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import androidx.annotation.Nullable;

import java.util.Locale;

import me.aap.utils.log.Log;

/** Speaks replies with the phone's Turkish text-to-speech voice. Main thread only. */
public final class AssistantSpeaker {
	private final Handler main = new Handler(Looper.getMainLooper());
	private final Context context;
	private final AudioAttributes attributes = new AudioAttributes.Builder()
			.setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
			.setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
	private final AudioFocusRequest focus = new AudioFocusRequest.Builder(
			AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attributes).build();
	private final Runnable timeout = () -> finish(true);
	private TextToSpeech tts;
	private boolean ready;
	private String pending;
	private Runnable done;
	private int utterance;

	public AssistantSpeaker(Context context) {
		this.context = context.getApplicationContext();
	}

	public boolean isSpeaking() {
		return pending != null;
	}

	/** Replaces anything being said. {@code onDone} runs when speech ends or cannot start. */
	public void speak(String text, @Nullable Runnable onDone) {
		stop();
		pending = text;
		done = onDone;
		utterance++;
		main.postDelayed(timeout, 8000L + text.length() * 120L);
		if (tts == null) {
			tts = new TextToSpeech(context, status -> main.post(() -> {
				if ((status != TextToSpeech.SUCCESS) || (tts == null) ||
						(tts.isLanguageAvailable(Locale.forLanguageTag("tr-TR")) <
								TextToSpeech.LANG_AVAILABLE)) {
					Log.w("No Turkish text-to-speech voice");
					close(true);
					return;
				}
				ready = true;
				tts.setLanguage(Locale.forLanguageTag("tr-TR"));
				tts.setAudioAttributes(attributes);
				tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
					@Override public void onStart(String id) { }
					@Override public void onDone(String id) { ended(id); }
					@Override public void onError(String id) { ended(id); }
				});
				start();
			}));
		} else if (ready) {
			start();
		}
	}

	private void ended(String id) {
		main.post(() -> {
			if (id.equals("assistant-" + utterance)) finish(true);
		});
	}

	private void start() {
		if (pending == null) return;
		int tone = AssistantPrefs.store().getIntPref(AssistantPrefs.TTS_TONE);
		tts.setPitch((tone == 1) ? 0.8f : (tone == 2) ? 1.2f : 1f);
		AudioManager audio = context.getSystemService(AudioManager.class);
		if (audio != null) audio.requestAudioFocus(focus);
		String text = pending.substring(0, Math.min(pending.length(),
				TextToSpeech.getMaxSpeechInputLength() - 1));
		if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "assistant-" + utterance) !=
				TextToSpeech.SUCCESS) finish(true);
	}

	/** Silences the voice; the pending completion is dropped, not run. */
	public void stop() {
		if (pending == null) return;
		utterance++;
		if (ready) tts.stop();
		finish(false);
	}

	public void close() {
		close(false);
	}

	private void close(boolean notify) {
		TextToSpeech t = tts;
		tts = null;
		ready = false;
		finish(notify);
		if (t != null) t.shutdown();
	}

	private void finish(boolean notify) {
		main.removeCallbacks(timeout);
		if (pending == null) return;
		pending = null;
		AudioManager audio = context.getSystemService(AudioManager.class);
		if (audio != null) audio.abandonAudioFocusRequest(focus);
		Runnable r = done;
		done = null;
		if (notify && (r != null)) r.run();
	}
}
