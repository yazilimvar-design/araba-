package me.aap.fermata.assistant;

import android.annotation.SuppressLint;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import me.aap.utils.log.Log;

/**
 * Listens offline for the wake phrase; no audio leaves the device or is stored. It stops itself
 * after one detection. The caller must hold RECORD_AUDIO and call {@link #stop()} before using
 * the microphone for anything else.
 */
public final class VoskWakeListener {
	private static final int RATE = 16000;
	/** Loading the model takes seconds, so it stays loaded. Guarded by the class lock. */
	private static Model model;
	private final Handler main = new Handler(Looper.getMainLooper());
	private final Thread thread;
	private volatile boolean stopped;
	/** Whether the microphone is (about to be) held; until then there is nothing to wait for. */
	private volatile boolean micHeld;

	public VoskWakeListener(File modelDir, String name, int sensitivity, Runnable onWake,
			Runnable onFailure) {
		thread = new Thread(() -> run(modelDir, name, sensitivity, onWake, onFailure),
				"assistant-wake");
		thread.start();
	}

	/**
	 * Stops listening; waits briefly so that the microphone is free on return. While the model is
	 * still loading (seconds on a first start) the thread holds no microphone, so the main thread
	 * does not wait for it.
	 */
	public void stop() {
		stopped = true;
		if (!micHeld) return;
		try {
			thread.join(400);
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
		}
	}

	private static synchronized Model model(File dir) throws Exception {
		if (model == null) model = new Model(dir.getAbsolutePath());
		return model;
	}

	@SuppressLint("MissingPermission")
	private void run(File dir, String name, int sensitivity, Runnable onWake, Runnable onFailure) {
		AudioRecord rec = null;
		boolean woke = false;
		try (Recognizer recognizer = new Recognizer(model(dir), RATE, WakeWord.grammar(name))) {
			recognizer.setWords(true);
			if (stopped) return;
			micHeld = true;
			int min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO,
					AudioFormat.ENCODING_PCM_16BIT);
			rec = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE,
					AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, RATE));
			rec.startRecording();
			short[] buf = new short[RATE / 10];
			while (!stopped && !woke) {
				int n = rec.read(buf, 0, buf.length);
				if (n <= 0) throw new IllegalStateException("Microphone read failed: " + n);
				if (recognizer.acceptWaveForm(buf, n)) {
					woke = WakeWord.accepts(words(recognizer.getResult()), name, sensitivity);
				}
			}
		} catch (Throwable ex) {
			// UnsatisfiedLinkError included: a missing native library must not crash the app.
			Log.e(ex, "Wake word listener failed");
			if (!stopped) main.post(onFailure);
		} finally {
			if (rec != null) rec.release();
		}
		if (woke) {
			main.post(() -> {
				if (!stopped) onWake.run();
			});
		}
	}

	static List<WakeWord.Word> words(String result) throws JSONException {
		List<WakeWord.Word> words = new ArrayList<>();
		JSONArray a = new JSONObject(result).optJSONArray("result");
		for (int i = 0; (a != null) && (i < a.length()); i++) {
			JSONObject w = a.getJSONObject(i);
			words.add(new WakeWord.Word(w.getString("word"), w.optDouble("conf", 0)));
		}
		return words;
	}
}
