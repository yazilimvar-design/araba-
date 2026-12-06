package me.aap.fermata.assistant;

import static java.nio.charset.StandardCharsets.UTF_8;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import me.aap.utils.log.Log;

/**
 * The offline Turkish model of the wake word, vosk-model-small-tr-0.3 (Apache-2.0,
 * https://alphacephei.com/vosk/models). It is not part of the APK or the repository: it is
 * downloaded once, and only files listed with a matching SHA-256 in the bundled manifest are
 * unpacked.
 */
public final class VoskModelStore {
	public static final String MODEL = "vosk-model-small-tr-0.3";
	private static final String MODEL_URL = "https://alphacephei.com/vosk/models/" + MODEL + ".zip";
	private static final String MANIFEST = "assistant/vosk-tr.sha256";
	private static final long MAX_BYTES = 100L << 20;
	private static boolean downloading;

	private VoskModelStore() {
	}

	public static File dir(Context ctx) {
		return new File(ctx.getNoBackupFilesDir(), MODEL);
	}

	public static boolean isReady(Context ctx) {
		return dir(ctx).isDirectory();
	}

	public static synchronized boolean isDownloading() {
		return downloading;
	}

	public static void delete(Context ctx) {
		if (!isDownloading()) {
			KNOWN.clear();
			deleteTree(dir(ctx));
		}
	}

	/** Downloads in the background; the result (null on success) is delivered on the main thread. */
	public static synchronized void download(Context context, Consumer<String> done) {
		if (downloading) return;
		downloading = true;
		Context ctx = context.getApplicationContext();
		new Thread(() -> {
			String error = null;
			File tmp = new File(ctx.getNoBackupFilesDir(), MODEL + ".tmp");
			try {
				deleteTree(tmp);
				Map<String, String> manifest;
				try (InputStream in = ctx.getAssets().open(MANIFEST)) {
					manifest = manifest(in);
				}
				HttpURLConnection c = (HttpURLConnection) new URL(MODEL_URL).openConnection();
				c.setConnectTimeout(15_000);
				c.setReadTimeout(30_000);
				try {
					if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
					try (InputStream in = c.getInputStream()) {
						unpack(in, tmp, manifest);
					}
				} finally {
					c.disconnect();
				}
				deleteTree(dir(ctx));
				if (!tmp.renameTo(dir(ctx))) throw new IOException("Cannot move the model into place");
			} catch (Throwable ex) {
				Log.e(ex, "Wake word model download failed");
				deleteTree(tmp);
				error = "Uyandırma ses modeli indirilemedi. İnterneti kontrol edip tekrar dene.";
			}
			String result = error;
			synchronized (VoskModelStore.class) {
				downloading = false;
			}
			new Handler(Looper.getMainLooper()).post(() -> done.accept(result));
		}, "assistant-model").start();
	}

	/** Parses "sha256  relative/path" lines. */
	static Map<String, String> manifest(InputStream in) throws IOException {
		Map<String, String> files = new LinkedHashMap<>();
		BufferedReader r = new BufferedReader(new InputStreamReader(in, UTF_8));
		for (String line = r.readLine(); line != null; line = r.readLine()) {
			if (line.isBlank()) continue;
			String[] p = line.trim().split("\\s+", 2);
			if ((p.length != 2) || !p[0].matches("[0-9a-f]{64}") || p[1].contains("..") ||
					p[1].startsWith("/")) throw new IOException("Bad model manifest");
			files.put(p[1], p[0]);
		}
		if (files.isEmpty()) throw new IOException("Empty model manifest");
		return files;
	}

	/** Unpacks exactly the manifest's files from below the archive's top folder. */
	static void unpack(InputStream zip, File target, Map<String, String> manifest)
			throws IOException {
		List<String> missing = new ArrayList<>(manifest.keySet());
		long total = 0;
		byte[] buf = new byte[1 << 16];
		MessageDigest sha;
		try {
			sha = MessageDigest.getInstance("SHA-256");
		} catch (NoSuchAlgorithmException ex) {
			throw new IOException(ex);
		}
		try (ZipInputStream in = new ZipInputStream(new BufferedInputStream(zip))) {
			for (ZipEntry e = in.getNextEntry(); e != null; e = in.getNextEntry()) {
				String name = e.getName().substring(e.getName().indexOf('/') + 1);
				// Entry names are only used when they equal a manifest path, so none can escape.
				if (e.isDirectory() || !missing.remove(name)) continue;
				File f = new File(target, name);
				File parent = f.getParentFile();
				if ((parent != null) && !parent.isDirectory() && !parent.mkdirs()) {
					throw new IOException("Cannot create " + parent);
				}
				sha.reset();
				try (OutputStream out = new FileOutputStream(f)) {
					for (int n = in.read(buf); n >= 0; n = in.read(buf)) {
						if ((total += n) > MAX_BYTES) throw new IOException("Model is too large");
						sha.update(buf, 0, n);
						out.write(buf, 0, n);
					}
				}
				StringBuilder hex = new StringBuilder();
				for (byte b : sha.digest()) hex.append(String.format("%02x", b & 0xff));
				if (!hex.toString().equals(manifest.get(name))) {
					throw new IOException("Checksum mismatch: " + name);
				}
			}
		}
		if (!missing.isEmpty()) throw new IOException("Files missing from the model: " + missing);
	}

	/**
	 * Whether every word of a custom wake name is known to the model. The small model keeps its
	 * word list inside Gr.fst as length-prefixed UTF-8 strings.
	 */
	public static boolean knows(Context ctx, String name) {
		// The scan reads the whole word list and runs on the main thread, so it is done once.
		Boolean known = KNOWN.get(name);
		if (known != null) return known;
		boolean result = scan(ctx, name);
		if (result) KNOWN.put(name, true);
		return result;
	}

	private static final java.util.Map<String, Boolean> KNOWN =
			new java.util.concurrent.ConcurrentHashMap<>();

	private static boolean scan(Context ctx, String name) {
		for (String word : WakeWord.name(name).split(" ")) {
			try (InputStream in = new FileInputStream(new File(dir(ctx), "Gr.fst"))) {
				if (!contains(in, word)) return false;
			} catch (IOException ex) {
				Log.e(ex, "Cannot read the model word list");
				return true;
			}
		}
		return true;
	}

	static boolean contains(InputStream in, String word) throws IOException {
		byte[] w = word.getBytes(UTF_8);
		byte[] p = ByteBuffer.allocate(4 + w.length).order(ByteOrder.LITTLE_ENDIAN)
				.putInt(w.length).put(w).array();
		// Knuth-Morris-Pratt, so the file is read once without holding it in memory.
		int[] fail = new int[p.length];
		for (int i = 1, k = 0; i < p.length; i++) {
			while ((k > 0) && (p[i] != p[k])) k = fail[k - 1];
			if (p[i] == p[k]) k++;
			fail[i] = k;
		}
		byte[] buf = new byte[1 << 16];
		for (int n = in.read(buf), k = 0; n >= 0; n = in.read(buf)) {
			for (int i = 0; i < n; i++) {
				while ((k > 0) && (buf[i] != p[k])) k = fail[k - 1];
				if (buf[i] == p[k]) k++;
				if (k == p.length) return true;
			}
		}
		return false;
	}

	private static void deleteTree(@Nullable File f) {
		if (f == null) return;
		File[] children = f.listFiles();
		if (children != null) for (File c : children) deleteTree(c);
		if (f.exists() && !f.delete()) Log.w("Cannot delete ", f);
	}
}
