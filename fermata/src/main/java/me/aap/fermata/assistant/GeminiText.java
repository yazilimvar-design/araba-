package me.aap.fermata.assistant;

import static java.nio.charset.StandardCharsets.UTF_8;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/** Text chat with the Gemini API, using the user's key. Calls block: run off the main thread. */
public final class GeminiText {
	public static final String DEFAULT_MODEL = "gemini-flash-latest";
	private static final String BASE = "https://generativelanguage.googleapis.com/v1beta/models/";
	private static final int MAX_TURNS = 12;
	private final List<String[]> history = new ArrayList<>();

	/** An error with a message that can be shown or spoken to the user. */
	public static final class AiException extends IOException {
		AiException(String message) {
			super(message);
		}
	}

	public synchronized void reset() {
		history.clear();
	}

	public String ask(String key, String model, String system, String text, boolean search)
			throws IOException {
		String body;
		synchronized (this) {
			body = request(system, history, text, search);
		}
		HttpURLConnection c = (HttpURLConnection)
				new URL(BASE + model + ":generateContent").openConnection();
		try {
			c.setConnectTimeout(10_000);
			c.setReadTimeout(30_000);
			c.setRequestMethod("POST");
			c.setDoOutput(true);
			c.setInstanceFollowRedirects(false);
			c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
			// The key travels in a header so that it never appears in a logged URL.
			c.setRequestProperty("x-goog-api-key", key);
			try (OutputStream out = c.getOutputStream()) {
				out.write(body.getBytes(UTF_8));
			}
			int code = c.getResponseCode();
			if (code != 200) throw new AiException(error(code));
			String answer;
			try (InputStream in = c.getInputStream()) {
				answer = answer(read(in));
			}
			synchronized (this) {
				history.add(new String[]{text, answer});
				while (history.size() > MAX_TURNS) history.remove(0);
			}
			return answer;
		} catch (AiException ex) {
			throw ex;
		} catch (IOException ex) {
			throw new AiException("Yapay zekâya ulaşamadım. İnternet bağlantını kontrol eder misin?");
		} finally {
			c.disconnect();
		}
	}

	static String error(int code) {
		return switch (code) {
			case 400, 401, 403 -> "Yapay zekâ anahtarı kabul edilmedi. Ayarlardan anahtarı kontrol et.";
			case 404 -> "Seçili yapay zekâ modeli bulunamadı. Ayarlardan model adını kontrol et.";
			case 429 -> "Yapay zekâ kullanım sınırı doldu. Biraz sonra tekrar deneyelim.";
			default -> "Yapay zekâ şu an cevap veremedi (hata " + code + ").";
		};
	}

	static String request(String system, List<String[]> history, String text, boolean search)
			throws AiException {
		try {
			JSONArray contents = new JSONArray();
			for (String[] turn : history) {
				contents.put(content("user", turn[0]));
				contents.put(content("model", turn[1]));
			}
			contents.put(content("user", text));
			JSONObject request = new JSONObject()
					.put("systemInstruction", new JSONObject().put("parts", parts(system)))
					.put("contents", contents);
			// Grounding with Google Search, for questions about current things.
			if (search) {
				request.put("tools",
						new JSONArray().put(new JSONObject().put("google_search", new JSONObject())));
			}
			return request.toString();
		} catch (JSONException ex) {
			throw new AiException("İstek hazırlanamadı.");
		}
	}

	private static JSONObject content(String role, String text) throws JSONException {
		return new JSONObject().put("role", role).put("parts", parts(text));
	}

	private static JSONArray parts(String text) throws JSONException {
		return new JSONArray().put(new JSONObject().put("text", text));
	}

	static String answer(String response) throws AiException {
		try {
			JSONArray parts = new JSONObject(response).getJSONArray("candidates").getJSONObject(0)
					.getJSONObject("content").getJSONArray("parts");
			StringBuilder b = new StringBuilder();
			for (int i = 0; i < parts.length(); i++) {
				JSONObject p = parts.getJSONObject(i);
				if (!p.optBoolean("thought")) b.append(p.optString("text"));
			}
			String text = b.toString().replaceAll("[*#`_]+", "").trim();
			if (!text.isEmpty()) return text;
		} catch (JSONException ignore) {
		}
		throw new AiException("Yapay zekâdan boş cevap geldi.");
	}

	private static String read(InputStream in) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] buf = new byte[8192];
		for (int n = in.read(buf); n >= 0; n = in.read(buf)) {
			out.write(buf, 0, n);
			if (out.size() > 1 << 20) throw new IOException("Response is too large");
		}
		return new String(out.toByteArray(), UTF_8);
	}
}
