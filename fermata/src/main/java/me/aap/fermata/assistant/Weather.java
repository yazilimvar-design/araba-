package me.aap.fermata.assistant;

import static java.nio.charset.StandardCharsets.UTF_8;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Locale;

/**
 * Weather for a named city from Open-Meteo (https://open-meteo.com, data CC BY 4.0, free for
 * non-commercial use, no key). The app has no location permission. Calls block.
 */
public final class Weather {
	private Weather() {
	}

	/** A spoken Turkish forecast, or an explanation of why there is none. */
	public static String report(String city, boolean tomorrow) {
		try {
			JSONObject place = place(city);
			if ((place == null) && city.matches(".{3,}(?:da|de|ta|te)(?:ki)?")) {
				// "ankarada" → "ankara"; tried second so that "Niğde" stays whole.
				place = place(city.replaceAll("(?:da|de|ta|te)(?:ki)?$", ""));
			}
			if (place == null) return "\"" + city + "\" adında bir yer bulamadım.";
			String json = get(String.format(Locale.ROOT, "https://api.open-meteo.com/v1/forecast" +
							"?latitude=%f&longitude=%f&timezone=auto&forecast_days=2" +
							"&current=temperature_2m,weather_code" +
							"&hourly=temperature_2m,precipitation_probability" +
							"&daily=weather_code,temperature_2m_max,temperature_2m_min," +
							"precipitation_probability_max",
					place.getDouble("latitude"), place.getDouble("longitude")));
			return describe(place.getString("name"), json, tomorrow);
		} catch (IOException | JSONException ex) {
			return "Hava durumuna şu an ulaşamadım. İnternet bağlantını kontrol eder misin";
		}
	}

	private static JSONObject place(String city) throws IOException, JSONException {
		JSONArray r = new JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=1" +
				"&language=tr&format=json&name=" + URLEncoder.encode(city, "UTF-8")))
				.optJSONArray("results");
		return ((r == null) || (r.length() == 0)) ? null : r.getJSONObject(0);
	}

	static String describe(String city, String json, boolean tomorrow) throws JSONException {
		JSONObject o = new JSONObject(json);
		JSONObject daily = o.getJSONObject("daily");
		int day = tomorrow ? 1 : 0;
		long min = Math.round(daily.getJSONArray("temperature_2m_min").getDouble(day));
		long max = Math.round(daily.getJSONArray("temperature_2m_max").getDouble(day));
		int rain = daily.getJSONArray("precipitation_probability_max").optInt(day);
		StringBuilder b = new StringBuilder(city).append(" için ");
		if (tomorrow) {
			b.append("yarın hava ").append(sky(daily.getJSONArray("weather_code").getInt(day)));
		} else {
			JSONObject now = o.getJSONObject("current");
			b.append("şu an hava ").append(sky(now.getInt("weather_code"))).append(", ")
					.append(Math.round(now.getDouble("temperature_2m"))).append(" derece");
		}
		b.append(". En düşük ").append(min).append(", en yüksek ").append(max)
				.append(" derece, yağış ihtimali yüzde ").append(rain).append('.');
		if (!tomorrow) {
			// "2026-12-05T14:15" → the next few three-hour steps of today.
			int hour = Integer.parseInt(o.getJSONObject("current").getString("time").substring(11, 13));
			JSONObject hourly = o.getJSONObject("hourly");
			for (int h = hour + 3, n = 0; (h < 24) && (n < 3); h += 3, n++) {
				b.append(" Saat ").append(h).append(" civarı ")
						.append(Math.round(hourly.getJSONArray("temperature_2m").getDouble(h)))
						.append(" derece.");
			}
		}
		return b.toString();
	}

	/** WMO weather interpretation codes. */
	static String sky(int code) {
		if (code == 0) return "açık";
		if (code <= 2) return "parçalı bulutlu";
		if (code == 3) return "kapalı";
		if (code <= 48) return "sisli";
		if (code <= 57) return "çiseli";
		if (code <= 67) return "yağmurlu";
		if (code <= 77) return "karlı";
		if (code <= 82) return "sağanak yağışlı";
		if (code <= 86) return "kar sağanaklı";
		return "gök gürültülü sağanak yağışlı";
	}

	private static String get(String url) throws IOException {
		HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
		try {
			c.setConnectTimeout(8000);
			c.setReadTimeout(10000);
			if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
			try (InputStream in = c.getInputStream()) {
				ByteArrayOutputStream out = new ByteArrayOutputStream();
				byte[] buf = new byte[4096];
				for (int n = in.read(buf); n >= 0; n = in.read(buf)) {
					out.write(buf, 0, n);
					if (out.size() > 1 << 18) throw new IOException("Response is too large");
				}
				return new String(out.toByteArray(), UTF_8);
			}
		} finally {
			c.disconnect();
		}
	}
}
