package me.aap.fermata.assistant;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

import me.aap.fermata.ui.voice.CarSpeech.Kind;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 28, application = android.app.Application.class)
public class GeminiOrderTest {
	@Test
	public void readsThePlaceAndWhatElseItMayBe() {
		GeminiOrder.Meant m = GeminiOrder.parse("json {\"is\":\"yol\",\"ad\":\"Ankara Bilkent Şehir Hastanesi, Çankaya, Ankara\"," +
				"\"diger\":[\"Etlik Şehir Hastanesi, Ankara\",\"\"]}");
		assertEquals(Kind.ROUTE, m.order().kind());
		assertEquals(List.of("Ankara Bilkent Şehir Hastanesi, Çankaya, Ankara", "Etlik Şehir Hastanesi, Ankara"), m.names());
	}

	@Test
	public void readsTheOtherOrders() {
		assertEquals(Kind.MAP, GeminiOrder.parse("{\"is\":\"uygulama\",\"ad\":\"map\"}").order().kind());
		assertEquals("Kral FM", GeminiOrder.parse("{\"is\":\"radyo\",\"ad\":\" Kral  FM \"}").order().text());
		assertEquals(Kind.END_ROUTE, GeminiOrder.parse("{\"is\":\"rotabitir\"}").order().kind());
	}

	@Test
	public void leavesQuestionsAndNonsenseAlone() {
		assertNull(GeminiOrder.parse("{\"is\":\"soru\"}"));
		assertNull(GeminiOrder.parse("{\"is\":\"yol\",\"ad\":\"\"}"));
		assertNull(GeminiOrder.parse("Bilmiyorum"));
		assertNull(GeminiOrder.parse("{\"is\":"));
	}
}
