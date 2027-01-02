package me.aap.fermata.ui.fragment;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import me.aap.fermata.R;
import me.aap.fermata.assistant.CarIntents;
import me.aap.fermata.assistant.CarMemory;
import me.aap.fermata.assistant.GeminiOrder;
import me.aap.fermata.media.lib.MediaLib.PlayableItem;
import me.aap.fermata.route.CarRoutes;
import me.aap.fermata.route.Destination;
import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.fermata.ui.fragment.CinemaOverlay.VoiceEffect;
import me.aap.fermata.ui.fragment.CinemaPolicy.Source;
import me.aap.fermata.ui.voice.CarSpeech;
import me.aap.fermata.ui.voice.CarSpeech.Kind;
import me.aap.fermata.ui.voice.CarSpeech.Order;
import me.aap.utils.app.App;

/** Does on the car screen what was said, and starts routes; the same for a touched place. */
final class CinemaVoice {
	/** News channels in the order they are tried; the one that is watched most goes first. */
	private static final String[] NEWS = {"TRT Haber", "NTV", "CNN Türk", "Habertürk", "A Haber", "Halk TV",
			"Sözcü TV", "Haber Global", "TGRT Haber", "24 TV", "Ülke TV", "Tele1", "Ekol TV"};
	private static final int GOOD = 55;
	private static final int EXACT = 90;
	/** Gemini must not keep the driver waiting. */
	private static final long MEANT_MILLIS = 7000;
	private int asked;
	private final MainActivityDelegate activity;
	private final CinemaOverlay screen;
	private final CinemaCatalog catalog;
	/** The place that was asked for last, as it was said. */
	@Nullable private String wanted;

	CinemaVoice(MainActivityDelegate activity, CinemaOverlay screen) {
		this.activity = activity;
		this.screen = screen;
		catalog = new CinemaCatalog(activity);
	}

	/** The lists are read while the driver still speaks. */
	void prepare() {
		catalog.load(Source.TV, tv -> catalog.load(Source.RADIO, radio -> {
		}));
	}

	void run(List<String> heard, Consumer<VoiceEffect> effect) {
		Order order = null;
		// The recognizer's guesses, best first: the first sure one counts.
		for (String h : heard) {
			Order o = CarSpeech.understand(h);
			if (o == null) continue;
			if (order == null) order = o;
			if (o.sure()) {
				order = o;
				break;
			}
		}
		if (order == null) {
			if (CarSpeech.isQuestion(heard.get(0))) effect.accept(VoiceEffect.OTHER);
			else interpret(heard, effect, () -> effect.accept(VoiceEffect.OTHER));
			return;
		}
		obey(order, heard, effect, true);
	}

	/**
	 * Asks Gemini what was meant, when the owner has given his key. {@code without} runs when it knows no
	 * better, is not there or takes too long.
	 */
	private void interpret(List<String> heard, Consumer<VoiceEffect> effect, Runnable without) {
		meant(heard, m -> {
			if (m == null) without.run();
			else if (m.order().kind() == Kind.ROUTE) written(m.names(), effect);
			else obey(m.order(), List.of(m.order().text()), effect, false);
		});
	}

	private void meant(List<String> heard, Consumer<GeminiOrder.Meant> result) {
		Context ctx = activity.getContext();
		String key = GeminiOrder.key(ctx);
		if (key.isEmpty()) {
			result.accept(null);
			return;
		}
		int id = ++asked;
		boolean[] answered = new boolean[1];
		Consumer<GeminiOrder.Meant> once = m -> {
			if (answered[0]) return;
			answered[0] = true;
			// Another sentence was spoken meanwhile: this one is not obeyed any more.
			result.accept((id == asked) ? m : null);
		};
		screen.say(text(R.string.cinema_understanding));
		activity.postDelayed(() -> once.accept(null), MEANT_MILLIS);
		App.get().execute(() -> GeminiOrder.ask(key, heard, CarRoutes.town(ctx))).main()
				.onCompletion((m, err) -> once.accept((err == null) ? m : null));
	}

	/** A place with its full name, as the map writes it. */
	private void written(List<String> names, Consumer<VoiceEffect> effect) {
		if (effect != null) effect.accept(VoiceEffect.RESUME);
		String name = names.get(0);
		wanted = name;
		screen.say(text(R.string.cinema_route_starting, name));
		// What is not found for sure is left to the map's own search, which knows far more places.
		CarRoutes.go(activity.getContext(), names, true, r -> routed(r, name, name), null);
	}

	/** @param ask whether Gemini may be asked for what is not found */
	private void obey(Order o, List<String> heard, Consumer<VoiceEffect> effect, boolean ask) {
		switch (o.kind()) {
			case APP -> effect.accept(app(o.text()));
			case NEWS -> news(effect);
			case NAME, CHANNEL, STATION -> name(o, ask ? names(heard, o) : heard, effect, ask ? heard : null);
			case NEXT, PREVIOUS -> {
				// The key press goes to the running player, so it has to run again first.
				effect.accept(VoiceEffect.RESUME);
				activity.postDelayed(() -> {
					if (o.kind() == Kind.NEXT) activity.getMediaSessionCallback().onSkipToNext();
					else activity.getMediaSessionCallback().onSkipToPrevious();
				}, 250);
			}
			case PAUSE -> {
				effect.accept(VoiceEffect.REPLACE);
				if (activity.getMediaServiceBinder().isPlaying()) activity.getMediaSessionCallback().onPause();
			}
			case PLAY -> {
				effect.accept(VoiceEffect.RESUME);
				activity.postDelayed(() -> {
					if (!activity.getMediaServiceBinder().isPlaying()) activity.getMediaSessionCallback().onPlay();
				}, 250);
			}
			case BACK -> {
				effect.accept(VoiceEffect.RESUME);
				activity.onBackPressed();
			}
			case CLOSE -> {
				effect.accept(VoiceEffect.REPLACE);
				screen.close();
			}
			case YOUTUBE -> {
				effect.accept(VoiceEffect.REPLACE);
				screen.say(text(R.string.cinema_searching, o.text()));
				screen.searchVideo(o.text(), !o.isSearch());
			}
			case MUSIC -> {
				effect.accept(VoiceEffect.REPLACE);
				music(o.text());
			}
			case ROUTE -> {
				effect.accept(VoiceEffect.RESUME);
				drive(o.text(), names(heard, o), heard);
			}
			case HOME -> {
				effect.accept(VoiceEffect.RESUME);
				home();
			}
			case WORK -> {
				effect.accept(VoiceEffect.RESUME);
				work();
			}
			case NEARBY -> {
				effect.accept(VoiceEffect.RESUME);
				screen.say(text(R.string.cinema_route_nearest, o.text()));
				CarRoutes.nearest(activity.getContext(), o.text(), r -> routed(r, o.text(), null));
			}
			case MAP -> {
				effect.accept(VoiceEffect.RESUME);
				map();
			}
			case WHERE -> {
				effect.accept(VoiceEffect.RESUME);
				screen.offer(places(), R.string.cinema_where);
			}
			case END_ROUTE -> {
				effect.accept(VoiceEffect.RESUME);
				screen.hidePlaces();
				screen.say(text(R.string.cinema_route_ending));
				CarRoutes.end(activity.getContext(), r -> screen.say(text((r == CarRoutes.Result.STARTED) ?
						R.string.cinema_route_ended : R.string.cinema_map_close)));
			}
			case SUGGEST -> {
				effect.accept(VoiceEffect.RESUME);
				suggest();
			}
		}
	}

	private VoiceEffect app(String key) {
		Source s = switch (key) {
			case "tv" -> Source.TV;
			case "radio" -> Source.RADIO;
			case "youtube" -> Source.YOUTUBE;
			case "music" -> Source.MUSIC;
			case "netflix" -> Source.NETFLIX;
			case "prime" -> Source.PRIME;
			case "tvplus" -> Source.TVPLUS;
			case "bein" -> Source.BEIN;
			default -> null;
		};
		if (s == null) {
			activity.showDashboard();
			return VoiceEffect.RESUME;
		}
		String last = s.isLibrary() ? CinemaUsage.last(activity.getContext(), s) : null;
		if (last == null) {
			screen.select(s);
			return VoiceEffect.REPLACE;
		}
		// "Radyoyu aç": the station that was on last, no list to read while driving.
		activity.getLib().getItem(last).main().onCompletion((item, err) -> {
			if (item instanceof PlayableItem p) play(p);
			else screen.select(s);
		});
		return VoiceEffect.REPLACE;
	}

	private void news(Consumer<VoiceEffect> effect) {
		catalog.load(Source.TV, all -> {
			PlayableItem best = null;
			int most = -1;
			for (String name : NEWS) {
				PlayableItem p = best(all, List.of(name), EXACT);
				if (p == null) continue;
				int n = CinemaUsage.count(activity.getContext(), Source.TV, p.getId());
				if (n > most) {
					most = n;
					best = p;
				}
			}
			effect.accept(VoiceEffect.REPLACE);
			if (best != null) play(best);
			else screen.select(Source.TV);
		});
	}

	/** Places he drives to, channels and the words of the orders: heard right more often when they are expected. */
	ArrayList<String> expectedWords() {
		ArrayList<String> words = new ArrayList<>(CarRoutes.recent(activity.getContext()));
		words.addAll(List.of("rotayı bitir", "navigasyonu kapat", "eve git", "işe git", "radyoyu aç", "Kral FM", "Power Türk",
				"Süper FM", "TRT 1", "ATV", "Kanal D", "Show TV", "Star TV", "YouTube müzik", "Kızılay", "Ulus", "Mamak", "Çankaya",
				"Keçiören", "Yenimahalle", "Etimesgut", "Batıkent", "Bilkent", "Etlik Şehir Hastanesi", "Bilkent Şehir Hastanesi",
				"Mamak Devlet Hastanesi", "Esenboğa Havalimanı", "Anıtkabir", "AŞTİ"));
		words.addAll(List.of(NEWS));
		return words;
	}

	/** Every way the recognizer wrote the name. */
	private static List<String> names(List<String> heard, Order first) {
		List<String> names = new ArrayList<>(heard.size());
		names.add(first.text());
		for (String h : heard) {
			Order o = CarSpeech.understand(h);
			if ((o != null) && (o.kind() == first.kind()) && !names.contains(o.text())) names.add(o.text());
		}
		return names;
	}

	private void name(Order o, List<String> names, Consumer<VoiceEffect> effect, @Nullable List<String> heard) {
		int needed = o.sure() ? GOOD : EXACT;
		if (o.kind() == Kind.STATION) {
			catalog.load(Source.RADIO, stations -> found(o, best(stations, names, needed), effect, heard));
			return;
		}
		catalog.load(Source.TV, channels -> {
			PlayableItem channel = best(channels, names, needed);
			if ((o.kind() == Kind.CHANNEL) || (fit(channel, names) == 100)) {
				found(o, channel, effect, heard);
				return;
			}
			catalog.load(Source.RADIO, stations -> {
				PlayableItem station = best(stations, names, needed);
				found(o, (fit(station, names) > fit(channel, names)) ? station : channel, effect, heard);
			});
		});
	}

	/** @param heard the sentence, when Gemini may still be asked what it means */
	private void found(Order o, @Nullable PlayableItem item, Consumer<VoiceEffect> effect, @Nullable List<String> heard) {
		if ((item == null) && (heard != null)) {
			interpret(heard, effect, () -> found(o, null, effect, null));
			return;
		}
		if (item != null) {
			effect.accept(VoiceEffect.REPLACE);
			play(item);
		} else if (!o.sure()) {
			effect.accept(VoiceEffect.OTHER);
		} else if (o.kind() != Kind.NAME) {
			effect.accept(VoiceEffect.RESUME);
			screen.say(text(R.string.cinema_not_found, o.text()));
		} else {
			effect.accept(VoiceEffect.REPLACE);
			if (o.isSong()) {
				music(o.text());
			} else {
				screen.say(text(R.string.cinema_searching, o.text()));
				screen.searchVideo(o.text(), true);
			}
		}
	}

	private void music(String words) {
		screen.say(text(R.string.cinema_searching, words));
		screen.searchMusic(words);
	}

	private void play(PlayableItem item) {
		screen.say(item.getName());
		screen.play(item);
	}

	@Nullable
	private static PlayableItem best(List<PlayableItem> all, List<String> names, int needed) {
		PlayableItem best = null;
		int most = needed - 1;
		for (PlayableItem p : all) {
			int f = fit(p, names);
			if (f > most) {
				most = f;
				best = p;
			}
		}
		return best;
	}

	private static int fit(@Nullable PlayableItem p, List<String> names) {
		int fit = 0;
		if (p != null) for (String n : names) fit = Math.max(fit, CarSpeech.fit(n, p.getName()));
		return fit;
	}

	/** The rows of the "Where to?" list. */
	List<CinemaMenu.Choice> places() {
		Context ctx = activity.getContext();
		List<CinemaMenu.Choice> rows = new ArrayList<>();
		rows.add(new CinemaMenu.Choice(ctx.getString(R.string.cinema_where_say),
				ctx.getString(R.string.cinema_where_example), R.drawable.boreal_ic_mic,
				activity::startGlobalVoiceControl));
		String home = CarMemory.get(CarMemory.HOME);
		String work = CarMemory.get(CarMemory.WORK);
		String missing = ctx.getString(R.string.cinema_where_missing);
		rows.add(new CinemaMenu.Choice(ctx.getString(R.string.cinema_where_home), home.isEmpty() ? missing : home,
				R.drawable.boreal_ic_home, this::home));
		rows.add(new CinemaMenu.Choice(ctx.getString(R.string.cinema_where_work), work.isEmpty() ? missing : work,
				R.drawable.boreal_ic_work, this::work));
		for (String place : CarRoutes.recent(ctx)) {
			rows.add(new CinemaMenu.Choice(place, null, R.drawable.boreal_ic_route, () -> drive(place, true)));
		}
		rows.add(new CinemaMenu.Choice(ctx.getString(R.string.cinema_where_map), null,
				R.drawable.boreal_ic_route, this::map));
		return rows;
	}

	private void home() {
		saved(CarMemory.get(CarMemory.HOME), R.string.cinema_where_home, R.string.cinema_home_missing);
	}

	private void work() {
		saved(CarMemory.get(CarMemory.WORK), R.string.cinema_where_work, R.string.cinema_work_missing);
	}

	private void saved(String address, int name, int missing) {
		if (address.isEmpty()) {
			screen.say(text(missing));
			return;
		}
		screen.say(text(R.string.cinema_route_starting, text(name)));
		CarRoutes.to(activity.getContext(), address, r -> routed(r, address, null));
	}

	/** @param exact the name of a place that was driven to before, not a spoken sentence */
	void drive(String place, boolean exact) {
		String name = exact ? place : title(Destination.names(place).get(0));
		wanted = place;
		screen.say(text(R.string.cinema_route_starting, name));
		if (exact) CarRoutes.to(activity.getContext(), place, r -> routed(r, place, place));
		else drive(place, List.of(place), List.of(place));
	}

	/** A spoken place: the address book of the phone first, then Gemini for the right name, then the list. */
	private void drive(String place, List<String> names, List<String> heard) {
		String name = title(Destination.names(place).get(0));
		wanted = place;
		screen.say(text(R.string.cinema_route_starting, name));
		CarRoutes.go(activity.getContext(), names, false, r -> routed(r, name, name), maybe -> meant(heard, m -> {
			if ((m != null) && (m.order().kind() == Kind.ROUTE)) written(m.names(), null);
			else offer(name, maybe);
		}));
	}

	/** "Yanlış burası", "önerileri getir": what else the last spoken place may be. */
	private void suggest() {
		String place = wanted;
		if (place == null) {
			List<String> recent = CarRoutes.recent(activity.getContext());
			if (recent.isEmpty()) {
				screen.offer(places(), R.string.cinema_where);
				return;
			}
			place = recent.get(0);
		}
		String name = title(Destination.names(place).get(0));
		screen.say(text(R.string.cinema_suggest_searching, name));
		CarRoutes.suggest(activity.getContext(), place, maybe -> offer(name, maybe));
	}

	/** The places that may be meant, to touch; the map's own search stands at the end. */
	private void offer(String name, List<CarRoutes.Place> maybe) {
		List<CinemaMenu.Choice> rows = new ArrayList<>(maybe.size() + 2);
		for (CarRoutes.Place p : maybe) {
			rows.add(new CinemaMenu.Choice(p.name(), p.detail(), R.drawable.boreal_ic_route, () -> {
				screen.say(text(R.string.cinema_route_starting, p.name()));
				CarRoutes.to(activity.getContext(), p, r -> routed(r, p.name(), p.name()));
			}));
		}
		rows.add(new CinemaMenu.Choice(text(R.string.cinema_suggest_map, name), null, R.drawable.search, () -> {
			screen.say(text(R.string.cinema_route_starting, name));
			CarRoutes.search(activity.getContext(), name, r -> routed(r, name, name));
		}));
		rows.add(new CinemaMenu.Choice(text(R.string.cinema_where_say), text(R.string.cinema_where_example),
				R.drawable.boreal_ic_mic, activity::startGlobalVoiceControl));
		screen.say(text(maybe.isEmpty() ? R.string.cinema_suggest_none : R.string.cinema_suggest_which, name));
		screen.offer(rows, R.string.cinema_suggest_title);
	}

	private void map() {
		CarRoutes.show(activity.getContext(), r -> {
			if (r == CarRoutes.Result.REFUSED) screen.say(text(R.string.cinema_map_refused));
		});
	}

	private void routed(CarRoutes.Result result, String place, @Nullable String remember) {
		screen.hidePlaces();
		if (result == CarRoutes.Result.REFUSED) {
			// Without Android Auto's help the phone's own map is the last way.
			boolean opened = CarIntents.navigate(place);
			screen.say(text(opened ? R.string.cinema_route_phone : R.string.cinema_map_refused));
			return;
		}
		if (remember != null) CarRoutes.remember(activity.getContext(), remember);
		if (result == CarRoutes.Result.STARTED) screen.say(text(R.string.cinema_route_started, place));
	}

	/** "kızılay" as it is written on a sign. */
	@NonNull
	static String title(String place) {
		Locale tr = Locale.forLanguageTag("tr");
		StringBuilder b = new StringBuilder(place.length());
		for (String w : place.trim().split("\\s+")) {
			if (w.isEmpty()) continue;
			if (b.length() > 0) b.append(' ');
			b.append(w.substring(0, 1).toUpperCase(tr)).append(w.substring(1));
		}
		return b.toString();
	}

	private String text(int id, Object... args) {
		return activity.getContext().getString(id, args);
	}
}
