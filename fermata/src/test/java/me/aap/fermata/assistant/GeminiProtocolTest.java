package me.aap.fermata.assistant;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 28, application = android.app.Application.class)
public class GeminiProtocolTest {
	@Test
	public void textRequestAndAnswer() throws Exception {
		JSONObject r = new JSONObject(GeminiText.request("sistem",
				List.<String[]>of(new String[]{"soru", "cevap"}), "yeni \"soru\""));
		assertEquals(3, r.getJSONArray("contents").length());
		assertEquals("model", r.getJSONArray("contents").getJSONObject(1).getString("role"));
		assertEquals("Merhaba!", GeminiText.answer("{\"candidates\":[{\"content\":{\"parts\":[" +
				"{\"text\":\"düşünce\",\"thought\":true},{\"text\":\"**Merhaba!**\"}]}}]}"));
		assertThrows(GeminiText.AiException.class, () -> GeminiText.answer("{}"));
	}

	@Test
	public void liveMessages() throws Exception {
		JSONObject setup = new JSONObject(GeminiLiveProtocol.setup("m", "Kore", "s"))
				.getJSONObject("setup");
		assertEquals("models/m", setup.getString("model"));
		assertTrue(setup.getJSONObject("generationConfig").toString().contains("Kore"));
		new JSONObject(GeminiLiveProtocol.audio("AAAA"));
		GeminiLiveProtocol.Message m = GeminiLiveProtocol.parse("{\"serverContent\":{" +
				"\"interrupted\":true,\"modelTurn\":{\"parts\":[{\"inlineData\":{" +
				"\"mimeType\":\"audio/pcm;rate=24000\",\"data\":\"AAAA\"}}]}},\"toolCall\":{" +
				"\"functionCalls\":[{\"id\":\"1\",\"name\":\"uygulama_komutu\"," +
				"\"args\":{\"komut\":\"radyo aç\"}}]}}");
		assertTrue(m.interrupted);
		assertEquals(1, m.audio.size());
		assertEquals("radyo aç", m.calls.get(0).command);
		assertTrue(GeminiLiveProtocol.parse("{\"setupComplete\":{}}").setupComplete);
	}
}
