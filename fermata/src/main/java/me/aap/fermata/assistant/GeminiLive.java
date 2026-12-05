package me.aap.fermata.assistant;

import static java.nio.charset.StandardCharsets.UTF_8;

import android.annotation.SuppressLint;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.media.audiofx.AcousticEchoCanceler;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import me.aap.utils.log.Log;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

/**
 * One live voice conversation: microphone audio goes to Gemini, its voice is played back and
 * it may ask the app to run a command. The user can interrupt by speaking. All callbacks arrive
 * on the main thread; {@link #close()} ends the session and releases the microphone.
 */
public final class GeminiLive extends WebSocketListener {
	public static final String DEFAULT_MODEL = "gemini-3.1-flash-live-preview";
	private static final String URL = "https://generativelanguage.googleapis.com/ws/" +
			"google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent";
	private static final long MAX_SESSION_MS = 5 * 60_000L;
	private static final long IDLE_MS = 90_000L;

	public interface Listener {
		void onLiveReady();

		void onLiveTranscript(String text);

		/** Runs an app command asked for by the model; returns whether the app understood it. */
		boolean onLiveCommand(String command);

		/** The session ended by itself; the message is null for a normal end. */
		void onLiveEnded(@Nullable String error);
	}

	private final Handler main = new Handler(Looper.getMainLooper());
	private final LinkedBlockingQueue<byte[]> playback = new LinkedBlockingQueue<>();
	private final Listener listener;
	private final String setup;
	private final OkHttpClient client;
	private final Runnable maxTimeout = () -> end(null);
	private final Runnable idleTimeout = () -> end(null);
	private WebSocket socket;
	private volatile boolean closed;
	private volatile boolean flush;
	private boolean started;
	private final StringBuilder transcript = new StringBuilder();

	public GeminiLive(String key, String model, String voice, String system, Listener listener)
			throws Exception {
		this.listener = listener;
		setup = GeminiLiveProtocol.setup(model, voice, system);
		client = new OkHttpClient.Builder().readTimeout(0, TimeUnit.MILLISECONDS)
				.pingInterval(20, TimeUnit.SECONDS).followRedirects(false).build();
		socket = client.newWebSocket(
				new Request.Builder().url(URL).header("x-goog-api-key", key).build(), this);
		main.postDelayed(maxTimeout, MAX_SESSION_MS);
		main.postDelayed(idleTimeout, IDLE_MS);
	}

	public void close() {
		if (closed) return;
		closed = true;
		main.removeCallbacks(maxTimeout);
		main.removeCallbacks(idleTimeout);
		playback.clear();
		socket.close(1000, null);
		client.dispatcher().executorService().shutdown();
	}

	private void end(@Nullable String error) {
		if (closed) return;
		close();
		listener.onLiveEnded(error);
	}

	@Override
	public void onOpen(@NonNull WebSocket ws, @NonNull Response response) {
		ws.send(setup);
	}

	@Override
	public void onMessage(@NonNull WebSocket ws, @NonNull String text) {
		handle(ws, text);
	}

	@Override
	public void onMessage(@NonNull WebSocket ws, @NonNull ByteString bytes) {
		handle(ws, bytes.string(UTF_8));
	}

	private void handle(WebSocket ws, String json) {
		if (closed) return;
		GeminiLiveProtocol.Message m;
		try {
			m = GeminiLiveProtocol.parse(json);
		} catch (Exception ex) {
			Log.e(ex, "Unreadable live message");
			return;
		}
		if (m.interrupted) {
			playback.clear();
			flush = true;
		}
		for (String a : m.audio) playback.add(Base64.decode(a, Base64.DEFAULT));
		main.post(() -> {
			if (closed) return;
			if (m.setupComplete && !started) {
				started = true;
				new Thread(this::record, "assistant-live-mic").start();
				new Thread(this::play, "assistant-live-out").start();
				listener.onLiveReady();
			}
			if (!m.audio.isEmpty() || !m.calls.isEmpty()) {
				main.removeCallbacks(idleTimeout);
				main.postDelayed(idleTimeout, IDLE_MS);
			}
			if (m.transcript != null) {
				transcript.append(m.transcript);
				listener.onLiveTranscript(transcript.toString().trim());
			}
			if (m.turnComplete || m.interrupted) transcript.setLength(0);
			for (GeminiLiveProtocol.Call call : m.calls) {
				boolean ok = GeminiLiveProtocol.COMMAND_TOOL.equals(call.name) &&
						!call.command.isBlank() && listener.onLiveCommand(call.command);
				if (closed) return;
				try {
					ws.send(GeminiLiveProtocol.toolResponse(call, ok));
				} catch (Exception ex) {
					Log.e(ex, "Failed to answer a live tool call");
				}
			}
			if (m.goAway) end(null);
		});
	}

	@Override
	public void onClosing(@NonNull WebSocket ws, int code, @NonNull String reason) {
		main.post(() -> end((code == 1000) ? null :
				"Canlı sohbet sunucu tarafından kapatıldı (" + code + "). Anahtarı ve model adını " +
						"kontrol et."));
	}

	@Override
	public void onFailure(@NonNull WebSocket ws, @NonNull Throwable t, @Nullable Response response) {
		String error = (response != null) ? GeminiText.error(response.code()) :
				"Canlı sohbet bağlantısı kurulamadı. İnternetini kontrol eder misin?";
		main.post(() -> end(error));
	}

	@SuppressLint("MissingPermission")
	private void record() {
		AudioRecord rec = null;
		AcousticEchoCanceler echo = null;
		try {
			int min = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO,
					AudioFormat.ENCODING_PCM_16BIT);
			rec = new AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, 16000,
					AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, 6400));
			if (AcousticEchoCanceler.isAvailable()) {
				echo = AcousticEchoCanceler.create(rec.getAudioSessionId());
				if (echo != null) echo.setEnabled(true);
			}
			rec.startRecording();
			byte[] buf = new byte[3200];
			while (!closed) {
				int n = rec.read(buf, 0, buf.length);
				if (n <= 0) throw new IllegalStateException("Microphone read failed: " + n);
				socket.send(GeminiLiveProtocol.audio(Base64.encodeToString(buf, 0, n, Base64.NO_WRAP)));
			}
		} catch (Exception ex) {
			Log.e(ex, "Live microphone failed");
			main.post(() -> end("Mikrofonu açamadım."));
		} finally {
			if (echo != null) echo.release();
			if (rec != null) rec.release();
		}
	}

	private void play() {
		AudioTrack track = null;
		try {
			int min = AudioTrack.getMinBufferSize(24000, AudioFormat.CHANNEL_OUT_MONO,
					AudioFormat.ENCODING_PCM_16BIT);
			track = new AudioTrack.Builder()
					.setAudioAttributes(new AudioAttributes.Builder()
							.setUsage(AudioAttributes.USAGE_ASSISTANT)
							.setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
					.setAudioFormat(new AudioFormat.Builder().setSampleRate(24000)
							.setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
							.setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
					.setBufferSizeInBytes(Math.max(min, 9600)).build();
			track.play();
			while (!closed) {
				if (flush) {
					flush = false;
					track.pause();
					track.flush();
					track.play();
				}
				byte[] data = playback.poll(100, TimeUnit.MILLISECONDS);
				// Written in slices so that an interruption is heard quickly.
				for (int off = 0; (data != null) && (off < data.length) && !closed && !flush; ) {
					int n = track.write(data, off, Math.min(4800, data.length - off));
					if (n <= 0) break;
					off += n;
				}
			}
		} catch (Exception ex) {
			Log.e(ex, "Live playback failed");
			main.post(() -> end("Sesi çalamadım."));
		} finally {
			if (track != null) track.release();
		}
	}
}
