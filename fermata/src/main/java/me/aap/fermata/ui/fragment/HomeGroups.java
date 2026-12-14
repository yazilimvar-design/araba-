package me.aap.fermata.ui.fragment;

import android.content.Context;
import android.widget.Toast;

import androidx.annotation.StringRes;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import me.aap.fermata.R;
import me.aap.fermata.assistant.CarIntents;
import me.aap.fermata.assistant.CarMemory;
import me.aap.fermata.assistant.CarPlaces;
import me.aap.fermata.assistant.TripCost;
import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.utils.ui.UiUtils;

/** The titled home groups: official movie services, frequent places, and fun and trip tools. */
final class HomeGroups {
	private HomeGroups() {
	}

	static void bind(DashboardTilesView view, int group, MainActivityDelegate activity,
			boolean editMode, Runnable changed) {
		Context ctx = view.getContext();
		List<DashboardTilesView.Tile> tiles = new ArrayList<>();
		if (group == R.id.dashboard_places_shelf) {
			places(ctx, activity, tiles, changed);
			view.bind(ctx.getString(R.string.places_group), tiles, editMode);
		} else if (group == R.id.dashboard_music_shelf) {
			// YouTube Music and Spotify are big tiles at the top of the home screen.
			tiles.add(new DashboardTilesView.Tile(ctx.getString(R.string.spotify_auto_tile),
					R.drawable.boreal_ic_car, () -> UiUtils.showAlert(ctx, R.string.spotify_auto_body),
					null));
			view.bind(ctx.getString(R.string.music_group), tiles, editMode);
		} else if (group == R.id.dashboard_tools_shelf) {
			tiles.add(new DashboardTilesView.Tile(ctx.getString(R.string.quiz_title),
					R.drawable.boreal_ic_mic, activity::startQuiz, null));
			tiles.add(new DashboardTilesView.Tile(ctx.getString(R.string.trip_cost),
					R.drawable.boreal_ic_car, () -> trip(activity, false), () -> trip(activity, true)));
			view.bind(ctx.getString(R.string.tools_group), tiles, editMode);
		} else {
			// Netflix and Prime Video are big tiles at the top of the home screen.
			for (StreamingServices.Service s : StreamingServices.ALL.subList(2, StreamingServices.ALL.size())) {
				tiles.add(new DashboardTilesView.Tile(s.name, R.drawable.boreal_ic_tv,
						() -> StreamingServices.open(activity, s), null));
			}
			view.bind(ctx.getString(R.string.movies_group), tiles, editMode);
		}
	}

	private static void places(Context ctx, MainActivityDelegate activity,
			List<DashboardTilesView.Tile> tiles, Runnable changed) {
		for (Map.Entry<String, String> place : CarPlaces.all().entrySet()) {
			String name = place.getKey();
			String address = place.getValue();
			CharSequence label = switch (name) {
				case CarPlaces.HOME -> ctx.getString(R.string.place_home);
				case CarPlaces.WORK -> ctx.getString(R.string.place_work);
				case CarPlaces.GYM -> ctx.getString(R.string.place_gym);
				default -> name;
			};
			Runnable edit = () -> editPlace(activity, name, address, changed);
			tiles.add(new DashboardTilesView.Tile(label, R.drawable.boreal_ic_car, () -> {
				if (address.isEmpty()) edit.run();
				else drive(activity, address);
			}, edit));
		}
		tiles.add(new DashboardTilesView.Tile(ctx.getString(R.string.places_add),
				R.drawable.boreal_ic_add, () -> {
			if (phoneOnly(activity)) return;
			ask(activity, R.string.places_name, "", name -> {
				if (!name.isBlank()) editPlace(activity, name, "", changed);
			});
		}, null));
	}

	/** One touch to a saved place; without an address it is asked for (on the phone). */
	static void goTo(MainActivityDelegate activity, String name, Runnable changed) {
		String address = CarPlaces.all().get(name);
		if ((address == null) || address.isEmpty()) changeAddress(activity, name, changed);
		else drive(activity, address);
	}

	static void changeAddress(MainActivityDelegate activity, String name, Runnable changed) {
		String address = CarPlaces.all().get(name);
		editPlace(activity, name, (address == null) ? "" : address, changed);
	}

	private static void drive(MainActivityDelegate activity, String address) {
		Context ctx = activity.getContext();
		if (!CarIntents.navigate(address)) {
			UiUtils.showAlert(ctx, R.string.setup_open_failed);
		} else if (activity.isCarActivity()) {
			Toast.makeText(ctx, R.string.places_on_phone, Toast.LENGTH_LONG).show();
		}
	}

	/** The car screen offers no text fields. */
	private static boolean phoneOnly(MainActivityDelegate activity) {
		if (!activity.isCarActivityNotMirror()) return false;
		UiUtils.showInfo(activity.getContext(), R.string.places_phone_only);
		return true;
	}

	private static void editPlace(MainActivityDelegate activity, String name, String address,
			Runnable changed) {
		if (phoneOnly(activity)) return;
		ask(activity, R.string.places_address, address, value -> {
			CarPlaces.save(name, value);
			changed.run();
		});
	}

	private static void ask(MainActivityDelegate activity, @StringRes int title, String value,
			Consumer<String> then) {
		UiUtils.queryText(activity.getContext(), title, R.drawable.boreal_ic_car, value).main()
				.onCompletion((text, err) -> {
					if ((err == null) && (text != null)) then.accept(text.trim());
				});
	}

	static void childMode(MainActivityDelegate activity) {
		if (activity.getMediaSessionCallback().isPlaying()) activity.getMediaSessionCallback().onPause();
		Context ctx = activity.getContext();
		CharSequence[] items = {ctx.getText(R.string.child_tale), ctx.getText(R.string.child_lullaby),
				ctx.getText(R.string.child_radio)};
		new MaterialAlertDialogBuilder(ctx).setTitle(R.string.child_mode)
				.setItems(items, (d, which) -> {
					if (which == 0) activity.tellTale();
					else activity.submitAssistantText((which == 1) ? "ninni çal" : "radyo çocuk");
				})
				.setNegativeButton(android.R.string.cancel, null).show();
	}

	/** Asks for what is missing (everything again after a long press), then for the trip. */
	private static void trip(MainActivityDelegate activity, boolean change) {
		if (phoneOnly(activity)) return;
		if (change || (TripCost.number(CarMemory.get(TripCost.CONSUMPTION)) <= 0)) {
			ask(activity, R.string.trip_consumption, CarMemory.get(TripCost.CONSUMPTION), c -> {
				if (valid(activity, c)) {
					CarMemory.set(TripCost.CONSUMPTION, c);
					ask(activity, R.string.trip_price, CarMemory.get(TripCost.FUEL_PRICE), p -> {
						if (valid(activity, p)) {
							CarMemory.set(TripCost.FUEL_PRICE, p);
							trip(activity, false);
						}
					});
				}
			});
			return;
		}
		if (TripCost.number(CarMemory.get(TripCost.FUEL_PRICE)) <= 0) {
			trip(activity, true);
			return;
		}
		ask(activity, R.string.trip_distance, "", km -> {
			if (!valid(activity, km)) return;
			ask(activity, R.string.trip_toll, "0", toll -> {
				String text = TripCost.estimate(TripCost.number(km),
						toll.isEmpty() ? 0 : TripCost.number(toll));
				if (text == null) {
					UiUtils.showAlert(activity.getContext(), R.string.trip_invalid);
				} else {
					UiUtils.showInfo(activity.getContext(), text);
				}
			});
		});
	}

	private static boolean valid(MainActivityDelegate activity, String value) {
		if (TripCost.number(value) > 0) return true;
		UiUtils.showAlert(activity.getContext(), R.string.trip_invalid);
		return false;
	}
}
