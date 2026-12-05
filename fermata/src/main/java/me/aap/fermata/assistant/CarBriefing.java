package me.aap.fermata.assistant;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import me.aap.fermata.auto.WelcomeGreetingPolicy;
import me.aap.utils.function.BooleanSupplier;
import me.aap.utils.function.LongSupplier;
import me.aap.utils.log.Log;
import me.aap.utils.pref.PreferenceStore;
import me.aap.utils.pref.PreferenceStore.Pref;

/** Opt-in spoken summary on the first car connection of a day. Speaks only; no microphone. */
public final class CarBriefing {
	public static final Pref<BooleanSupplier> ENABLED =
			Pref.b("ASSISTANT_BRIEFING", false).withInheritance(false);
	private static final Pref<LongSupplier> LAST_DAY =
			Pref.l("ASSISTANT_BRIEFING_DAY", 0L).withInheritance(false);

	private CarBriefing() {
	}

	/** Returns true when a briefing will be spoken, so that no second greeting is needed. */
	public static boolean onCarConnected(Context context) {
		try {
			PreferenceStore store = AssistantPrefs.store();
			Calendar now = Calendar.getInstance();
			long today = now.get(Calendar.YEAR) * 1000L + now.get(Calendar.DAY_OF_YEAR);
			if (!store.getBooleanPref(ENABLED) || (store.getLongPref(LAST_DAY) == today)) return false;
			store.applyLongPref(LAST_DAY, today);
			Context app = context.getApplicationContext();
			Handler main = new Handler(Looper.getMainLooper());
			new Thread(() -> {
				String text = text();
				main.postDelayed(() -> {
					AssistantSpeaker speaker = new AssistantSpeaker(app);
					speaker.speak(text, speaker::close);
				}, 2500);
			}, "assistant-briefing").start();
			return true;
		} catch (Throwable failure) {
			Log.e(failure, "Car briefing failed");
			return false;
		}
	}

	/** Greeting, date, weather of the saved city and the notes. Blocks for the weather. */
	public static String text() {
		Date now = new Date();
		Calendar c = Calendar.getInstance();
		String hello = switch (WelcomeGreetingPolicy.partOfDay(c.get(Calendar.HOUR_OF_DAY))) {
			case MORNING -> "Günaydın";
			case DAY -> "İyi günler";
			case EVENING -> "İyi akşamlar";
			case NIGHT -> "İyi geceler";
		};
		String name = AssistantPrefs.userName();
		StringBuilder b = new StringBuilder(hello);
		if (!name.isEmpty()) b.append(' ').append(name);
		b.append(". Bugün ")
				.append(new SimpleDateFormat("d MMMM EEEE", Locale.forLanguageTag("tr-TR")).format(now))
				.append('.');
		String city = CarMemory.get(CarMemory.CITY);
		if (!city.isEmpty()) b.append(' ').append(Weather.report(city, false));
		int notes = CarMemory.notes().size();
		if (notes != 0) b.append(' ').append(notes).append(" notun var; \"notlarımı oku\" diyebilirsin.");
		return b.append(" İyi yolculuklar.").toString();
	}
}
