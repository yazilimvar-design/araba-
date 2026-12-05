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
				List.<String[]>of(new String[]{"soru", "cevap"}), "yeni \"soru\"", false));
		assertEquals(3, r.getJSONArray("contents").length());
		assertEquals("model", r.getJSONArray("contents").getJSONObject(1).getString("role"));
		assertEquals("Merhaba!", GeminiText.answer("{\"candidates\":[{\"content\":{\"parts\":[" +
				"{\"text\":\"düşünce\",\"thought\":true},{\"text\":\"**Merhaba!**\"}]}}]}"));
		assertThrows(GeminiText.AiException.class, () -> GeminiText.answer("{}"));
	}

	@Test
	public void searchGroundingIsOptIn() throws Exception {
		assertTrue(GeminiText.request("s", List.of(), "q", true).contains("google_search"));
		assertTrue(!GeminiText.request("s", List.of(), "q", false).contains("tools"));
	}

	@Test
	public void weatherReport() throws Exception {
		StringBuilder hours = new StringBuilder("0");
		for (int i = 1; i < 48; i++) hours.append(',').append(i % 24);
		String json = "{\"current\":{\"time\":\"2026-12-05T14:15\",\"temperature_2m\":11.6," +
				"\"weather_code\":61},\"hourly\":{\"temperature_2m\":[" + hours + "]}," +
				"\"daily\":{\"weather_code\":[61,0],\"temperature_2m_max\":[15,9]," +
				"\"temperature_2m_min\":[4,1],\"precipitation_probability_max\":[80,0]}}";
		String today = Weather.describe("Ankara", json, false);
		assertTrue(today, today.contains("yağmurlu, 12 derece"));
		assertTrue(today, today.contains("Saat 17 civarı 17 derece"));
		assertTrue(Weather.describe("Ankara", json, true).contains("yarın hava açık"));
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
