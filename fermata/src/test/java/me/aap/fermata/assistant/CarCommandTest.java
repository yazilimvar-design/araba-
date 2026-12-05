package me.aap.fermata.assistant;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Locale;

import me.aap.fermata.ui.voice.VoiceIntentParser;

public class CarCommandTest {
	private static CarCommand is(String phrase, CarCommand.Type type, String text) {
		CarCommand c = CarCommand.parse(phrase);
		assertNotNull(phrase, c);
		assertEquals(phrase, type, c.type);
		assertEquals(phrase, text, c.text);
		return c;
	}

	@Test
	public void places() {
		is("Eve git", CarCommand.Type.NAVIGATE_HOME, "");
		is("beni işe götür", CarCommand.Type.NAVIGATE_WORK, "");
		is("Kızılay'a yol tarifi ver", CarCommand.Type.NAVIGATE, "kızılay");
		is("navigasyon Anıtkabir", CarCommand.Type.NAVIGATE, "anıtkabir");
		is("navigasyonu aç", CarCommand.Type.NAVIGATE, "");
		is("en yakın benzinlik", CarCommand.Type.NEARBY, "benzinlik");
		is("yakındaki eczaneyi bul", CarCommand.Type.NEARBY, "eczane");
		is("nöbetçi eczane bul", CarCommand.Type.NEARBY, "nöbetçi eczane");
		is("hastane bul", CarCommand.Type.NEARBY, "hastane");
		is("otopark ara", CarCommand.Type.NEARBY, "otopark");
		is("benzinim bitiyor", CarCommand.Type.NEARBY, "benzin istasyonu");
		is("ev adresim Mamak 1. cadde olarak kaydet", CarCommand.Type.SET_HOME, "mamak 1 cadde");
	}

	@Test
	public void weather() {
		is("hava nasıl", CarCommand.Type.WEATHER, "");
		is("Ankara'da hava nasıl?", CarCommand.Type.WEATHER, "ankara");
		is("niğde hava durumu", CarCommand.Type.WEATHER, "niğde");
		assertTrue(is("yarın hava nasıl olacak", CarCommand.Type.WEATHER, "").flag);
		assertTrue(is("ankara yarın hava durumu", CarCommand.Type.WEATHER, "ankara").flag);
		is("şehrim Ankara", CarCommand.Type.SET_CITY, "ankara");
	}

	@Test
	public void calls() {
		assertEquals("112", is("112 ara", CarCommand.Type.DIAL_NUMBER, "").phone);
		assertEquals("05321234567",
				is("0532 123 45 67 numarasını ara", CarCommand.Type.DIAL_NUMBER, "").phone);
		assertEquals("05321234567",
				is("annemin numarası 0532 123 45 67 kaydet", CarCommand.Type.SAVE_CONTACT, "annem").phone);
		is("annemi ara", CarCommand.Type.DIAL_NAME, "annemi");
		assertTrue(is("Ali'yi telefonla ara", CarCommand.Type.DIAL_NAME, "ali").flag);
		assertEquals("123", CarMemory.find("annem\t123", "annemi"));
		assertEquals("5", CarMemory.find("ali\t5", "ali"));
		assertNull(CarMemory.find("ali\t5", "veli"));
	}

	@Test
	public void parkingNotesAndReminders() {
		is("park ettim", CarCommand.Type.PARK_SAVE, "");
		is("arabayı buraya park ettim B2 45", CarCommand.Type.PARK_SAVE, "b2 45");
		is("park yerimi kaydet eksi iki", CarCommand.Type.PARK_SAVE, "eksi iki");
		is("arabam nerede", CarCommand.Type.PARK_ASK, "");
		is("not al süt al", CarCommand.Type.NOTE_ADD, "süt al");
		is("not al", CarCommand.Type.NOTE_ADD, "");
		is("notlarımı oku", CarCommand.Type.NOTE_READ, "");
		is("notlarımı sil", CarCommand.Type.NOTE_CLEAR, "");
		assertEquals(600, is("10 dakika sonra hatırlat", CarCommand.Type.TIMER, "").value);
		assertEquals(1800, is("yarım saat sonra bana fırını hatırlat", CarCommand.Type.TIMER,
				"fırını").value);
		assertEquals(1500, is("yirmi beş dakikalık zamanlayıcı kur", CarCommand.Type.TIMER, "").value);
		assertEquals(18 * 60 + 30,
				is("saat 18:30'da ilacı hatırlat", CarCommand.Type.ALARM, "ilacı").value);
		assertEquals(7 * 60 + 30, is("saat 7 buçukta uyandır",
				CarCommand.Type.ALARM, "").value);
		assertEquals("a\nb", CarMemory.add("a", "b"));
		assertEquals(30, CarMemory.lines(CarMemory.add("x\n".repeat(40), "y")).size());
	}

	@Test
	public void carHardwareIsRefused() {
		is("klimayı aç", CarCommand.Type.CAR_CONTROL, "");
		is("camları kapat", CarCommand.Type.CAR_CONTROL, "");
		is("silecekleri çalıştır", CarCommand.Type.CAR_CONTROL, "");
	}

	@Test
	public void mediaCommandsAreLeftToTheMediaGrammar() {
		Locale tr = Locale.forLanguageTag("tr");
		for (String phrase : new String[]{"radyo aç", "kral fm aç", "show tv aç", "sonraki", "duraklat",
				"devam et", "sesi aç", "sesi kapat", "youtube'da tarkan ara", "youtube'da tarkan oynat",
				"ayarları aç", "ana sayfa", "favorileri oynat", "internette hava durumu ara", "haber kanalı aç"}) {
			assertNull(phrase, CarCommand.parse(phrase));
			assertNotNull(phrase, VoiceIntentParser.parse(phrase, tr));
		}
		// A bare "X ara" stays a search unless X is a saved name.
		assertTrue(!is("tarkan ara", CarCommand.Type.DIAL_NAME, "tarkan").flag);
	}
}
