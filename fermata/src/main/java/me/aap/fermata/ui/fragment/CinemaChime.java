package me.aap.fermata.ui.fragment;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;

import me.aap.fermata.R;
import me.aap.utils.log.Log;

/**
 * Two short springy sounds, the owner's wish of 2 Jan 2027: one going up when the microphone listens, another one
 * going down when it has heard enough. Nothing is spoken.
 */
final class CinemaChime {
	private static final long LENGTH = 700;
	private static final AudioAttributes SOUND = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
			.setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
	private final Handler handler = new Handler(Looper.getMainLooper());
	private final AudioManager audio;
	private final AudioFocusRequest focus;
	private final SoundPool pool;
	private final int up;
	private final int down;
	private boolean listens;

	CinemaChime(Context ctx) {
		audio = (AudioManager) ctx.getApplicationContext().getSystemService(Context.AUDIO_SERVICE);
		focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(SOUND)
				.setOnAudioFocusChangeListener(change -> {
				}, handler).build();
		pool = new SoundPool.Builder().setMaxStreams(2).setAudioAttributes(SOUND).build();
		up = pool.load(ctx, R.raw.boing_up, 1);
		down = pool.load(ctx, R.raw.boing_down, 1);
	}

	void listening() {
		if (listens) return;
		listens = true;
		play(up, true);
	}

	void heard() {
		if (!listens) return;
		listens = false;
		// The recognizer still works on the sentence and may hold the sound: it must not lose it.
		play(down, false);
	}

	/** The car plays the sound of the phone only while somebody asks for it. */
	private void play(int sound, boolean ask) {
		try {
			if (ask && (audio != null)) {
				handler.removeCallbacksAndMessages(null);
				audio.requestAudioFocus(focus);
				handler.postDelayed(() -> audio.abandonAudioFocusRequest(focus), LENGTH);
			}
			pool.play(sound, 0.8F, 0.8F, 1, 0, 1F);
		} catch (RuntimeException ex) {
			Log.w("No sound for the microphone: ", ex.getClass().getSimpleName());
		}
	}

	void release() {
		handler.removeCallbacksAndMessages(null);
		if (audio != null) audio.abandonAudioFocusRequest(focus);
		pool.release();
	}
}
