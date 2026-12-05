package me.aap.fermata.assistant;

import androidx.annotation.Nullable;

import java.util.Locale;

import me.aap.utils.function.Supplier;
import me.aap.utils.pref.PreferenceStore.Pref;

/** Fuel and toll estimate from values the user entered; no price is looked up or assumed. */
public final class TripCost {
	public static final Pref<Supplier<String>> CONSUMPTION =
			Pref.s("TRIP_CONSUMPTION", "").withInheritance(false);
	public static final Pref<Supplier<String>> FUEL_PRICE =
			Pref.s("TRIP_FUEL_PRICE", "").withInheritance(false);

	private TripCost() {
	}

	/** A non negative decimal with a comma or a point; negative when it is not one. */
	public static double number(@Nullable String text) {
		if (text == null) return -1;
		String t = text.trim().replace(',', '.');
		return t.matches("[0-9]{1,6}(?:\\.[0-9]{1,3})?") ? Double.parseDouble(t) : -1;
	}

	public static double oneWay(double km, double litresPer100, double price, double toll) {
		return km * litresPer100 / 100 * price + toll;
	}

	/** The spoken and shown answer, or null when a saved value is missing. */
	@Nullable
	public static String describe(double km, double litresPer100, double price, double toll) {
		if ((km <= 0) || (litresPer100 <= 0) || (price <= 0) || (toll < 0)) return null;
		double one = oneWay(km, litresPer100, price, toll);
		Locale tr = Locale.forLanguageTag("tr-TR");
		String text = String.format(tr, "%.0f kilometre için tahmini masraf: tek yön %.0f lira, " +
				"gidiş dönüş %.0f lira. Yakıt %.1f litre (tek yön)", km, one, 2 * one,
				km * litresPer100 / 100);
		if (toll > 0) text += String.format(tr, ", tek yön geçiş ücreti %.0f lira dahil", toll);
		return text + ".";
	}

	@Nullable
	public static String estimate(double km, double toll) {
		return describe(km, number(CarMemory.get(CONSUMPTION)), number(CarMemory.get(FUEL_PRICE)),
				toll);
	}
}
