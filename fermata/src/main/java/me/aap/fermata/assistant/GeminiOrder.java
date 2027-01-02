package me.aap.fermata.assistant;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import me.aap.fermata.ui.voice.CarSpeech.Kind;
import me.aap.fermata.ui.voice.CarSpeech.Order;

/**
 * What a sentence means that the rules of the car screen do not know, or that was heard wrong: Gemini
 * names the order and the full, correct name of the place. Only with the owner's own key; the call blocks.
 */
public final class GeminiOrder {
	/** @param names the place as the map writes it, the likeliest first; empty for anything else */
	public record Meant(@NonNull Order order, @NonNull List<String> names) {
	}

	private static final GeminiText CHAT = new GeminiText();
	private static final String SYSTEM = """
			Sen bir arabanın ekranındaki sesli komutları çözüyorsun. Sürücünün Türkçe cümlesi yazıya çevrildi ve yanlış duyulmuş \
			olabilir; birkaç tahmin verilir, ilki en olasısı. Sürücünün ne istediğini bul. Cevabın yalnızca tek satır JSON olsun, \
			başka hiçbir şey yazma: {"is":"...","ad":"...","diger":["..."]}
			"is" şunlardan biri:
			yol: bir yere gitmek istiyor. "ad" yerin Google Haritalar'da geçen tam ve doğru adı, sonunda ilçe ve il. Yanlış duyulan \
			adı düzelt, kısaltmayı aç, yönelme ekini at. Şehir söylenmediyse sürücünün bulunduğu şehirdeki yeri seç. "diger" en \
			fazla üç başka olası yer.
			yakin: en yakın benzinci, eczane, otopark gibi bir tür. "ad" türün adı.
			ev, isyeri: eve ya da işe gitmek.
			rotabitir: yol tarifini kapatmak. yerler: başka yer önerileri ya da yanlış yer bulundu.
			kanal, radyo: bir televizyon kanalı ya da radyo istasyonu açmak. "ad" doğru adı.
			muzik: şarkı ya da sanatçı çalmak. "ad" şarkı ve sanatçı. video: YouTube'da bir şey izlemek. "ad" aranacak sözler.
			uygulama: bir uygulamayı açmak. "ad" şunlardan biri: tv, radio, youtube, music, netflix, prime, tvplus, bein, map, home.
			haber: haber kanalı açmak. sonraki, onceki, dur, devam, geri: çalanı yönetmek.
			soru: bilgi sorusu, sohbet ya da bunların hiçbiri.""";

	private GeminiOrder() {
	}

	/** The key of the owner, empty when the talking assistant is switched off or has none. */
	@NonNull
	public static String key(@NonNull Context ctx) {
		return AssistantPrefs.store().getBooleanPref(AssistantPrefs.AI) ? AssistantKeys.get(ctx) : "";
	}

	/** Null for a question or a sentence that is no order. */
	@Nullable
	public static Meant ask(@NonNull String key, @NonNull List<String> heard, @NonNull String city) throws IOException {
		StringBuilder b = new StringBuilder(160);
		if (!city.isEmpty()) b.append("Sürücünün bulunduğu yer: ").append(city).append('\n');
		for (int i = 0; i < Math.min(5, heard.size()); i++) b.append(i + 1).append(": ").append(heard.get(i)).append('\n');
		synchronized (CHAT) {
			CHAT.reset();
			return parse(CHAT.ask(key, AssistantPrefs.model(AssistantPrefs.TEXT_MODEL, GeminiText.DEFAULT_MODEL),
					SYSTEM, b.toString().trim(), false));
		}
	}

	@Nullable
	static Meant parse(@NonNull String answer) {
		int from = answer.indexOf('{');
		int to = answer.lastIndexOf('}');
		if ((from < 0) || (to < from)) return null;
		try {
			JSONObject o = new JSONObject(answer.substring(from, to + 1));
			String name = line(o.optString("ad"));
			Kind kind = switch (o.optString("is").trim()) {
				case "yol" -> Kind.ROUTE;
				case "yakin" -> Kind.NEARBY;
				case "ev" -> Kind.HOME;
				case "isyeri" -> Kind.WORK;
				case "rotabitir" -> Kind.END_ROUTE;
				case "yerler" -> Kind.SUGGEST;
				case "kanal" -> Kind.CHANNEL;
				case "radyo" -> Kind.STATION;
				case "muzik" -> Kind.MUSIC;
				case "video" -> Kind.YOUTUBE;
				case "uygulama" -> name.equals("map") ? Kind.MAP : Kind.APP;
				case "haber" -> Kind.NEWS;
				case "sonraki" -> Kind.NEXT;
				case "onceki" -> Kind.PREVIOUS;
				case "dur" -> Kind.PAUSE;
				case "devam" -> Kind.PLAY;
				case "geri" -> Kind.BACK;
				default -> null;
			};
			if (kind == null) return null;
			boolean named = switch (kind) {
				case ROUTE, NEARBY, CHANNEL, STATION, MUSIC, YOUTUBE, APP -> true;
				default -> false;
			};
			if (named && name.isEmpty()) return null;
			List<String> names = new ArrayList<>();
			if (kind == Kind.ROUTE) {
				names.add(name);
				JSONArray others = o.optJSONArray("diger");
				for (int i = 0; (others != null) && (i < others.length()) && (names.size() < 4); i++) {
					String n = line(others.optString(i));
					if (!n.isEmpty() && !names.contains(n)) names.add(n);
				}
			}
			return new Meant(new Order(kind, named ? name : "", true, ""), names);
		} catch (JSONException ex) {
			return null;
		}
	}

	private static String line(String s) {
		String t = s.replaceAll("\\s+", " ").trim();
		return (t.length() > 120) ? t.substring(0, 120) : t;
	}
}
