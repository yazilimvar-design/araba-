package me.aap.fermata.assistant;

import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** JSON messages of the Gemini Live API (BidiGenerateContent). */
final class GeminiLiveProtocol {
	static final String COMMAND_TOOL = "uygulama_komutu";

	static final class Call {
		final String id;
		final String name;
		final String command;

		Call(String id, String name, String command) {
			this.id = id;
			this.name = name;
			this.command = command;
		}
	}

	static final class Message {
		boolean setupComplete;
		boolean interrupted;
		boolean turnComplete;
		boolean goAway;
		@Nullable
		String transcript;
		final List<String> audio = new ArrayList<>();
		final List<Call> calls = new ArrayList<>();
	}

	private GeminiLiveProtocol() {
	}

	static String setup(String model, String voice, String system) throws JSONException {
		JSONObject speech = new JSONObject().put("voiceConfig", new JSONObject()
				.put("prebuiltVoiceConfig", new JSONObject().put("voiceName", voice)));
		JSONObject tool = new JSONObject()
				.put("name", COMMAND_TOOL)
				.put("description", "Uygulamada komut çalıştırır. Komut kısa Türkçe olmalı, " +
						"örneğin: radyo aç, show tv aç, youtube'da tarkan oynat, sonraki, duraklat, " +
						"sesi aç, ayarları aç, ankara kızılay yol tarifi, en yakın eczane bul, " +
						"eve git, 10 dakika sonra hatırlat, not al süt al.")
				.put("parameters", new JSONObject().put("type", "OBJECT")
						.put("properties", new JSONObject()
								.put("komut", new JSONObject().put("type", "STRING")))
						.put("required", new JSONArray().put("komut")));
		return new JSONObject().put("setup", new JSONObject()
				.put("model", "models/" + model)
				.put("generationConfig", new JSONObject()
						.put("responseModalities", new JSONArray().put("AUDIO"))
						.put("speechConfig", speech))
				.put("systemInstruction", new JSONObject()
						.put("parts", new JSONArray().put(new JSONObject().put("text", system))))
				.put("tools", new JSONArray().put(new JSONObject()
						.put("functionDeclarations", new JSONArray().put(tool))))
				.put("outputAudioTranscription", new JSONObject())).toString();
	}

	static String audio(String base64Pcm16k) {
		// Base64 needs no JSON escaping; building the string directly avoids per-chunk objects.
		return "{\"realtimeInput\":{\"audio\":{\"mimeType\":\"audio/pcm;rate=16000\",\"data\":\"" +
				base64Pcm16k + "\"}}}";
	}

	static String toolResponse(Call call, boolean ok) throws JSONException {
		return new JSONObject().put("toolResponse", new JSONObject().put("functionResponses",
				new JSONArray().put(new JSONObject().put("id", call.id).put("name", call.name)
						.put("response", new JSONObject().put("result",
								ok ? "komut uygulandı" : "bu komut desteklenmiyor"))))).toString();
	}

	static Message parse(String json) throws JSONException {
		Message m = new Message();
		JSONObject o = new JSONObject(json);
		m.setupComplete = o.has("setupComplete");
		m.goAway = o.has("goAway");
		JSONObject content = o.optJSONObject("serverContent");
		if (content != null) {
			m.interrupted = content.optBoolean("interrupted");
			m.turnComplete = content.optBoolean("turnComplete");
			JSONObject t = content.optJSONObject("outputTranscription");
			if (t != null) m.transcript = t.optString("text");
			JSONObject turn = content.optJSONObject("modelTurn");
			JSONArray parts = (turn == null) ? null : turn.optJSONArray("parts");
			for (int i = 0; (parts != null) && (i < parts.length()); i++) {
				JSONObject data = parts.getJSONObject(i).optJSONObject("inlineData");
				if ((data != null) && data.optString("mimeType").startsWith("audio/")) {
					m.audio.add(data.optString("data"));
				}
			}
		}
		JSONObject tool = o.optJSONObject("toolCall");
		JSONArray calls = (tool == null) ? null : tool.optJSONArray("functionCalls");
		for (int i = 0; (calls != null) && (i < calls.length()); i++) {
			JSONObject c = calls.getJSONObject(i);
			JSONObject args = c.optJSONObject("args");
			m.calls.add(new Call(c.optString("id"), c.optString("name"),
					(args == null) ? "" : args.optString("komut")));
		}
		return m;
	}
}
