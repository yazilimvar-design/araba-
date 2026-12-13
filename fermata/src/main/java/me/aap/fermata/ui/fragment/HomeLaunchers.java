package me.aap.fermata.ui.fragment;

import android.content.Context;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import me.aap.fermata.R;

/**
 * The fixed home tiles that are not add-ons: official services by name (their own app icon is
 * read from the phone at run time, see {@link AppIcons}), directions and child mode.
 */
final class HomeLaunchers {
	static final String YOUTUBE_PACKAGE = "com.google.android.youtube";

	enum Kind {SERVICE, ROUTES, CHILD, MAP}

	static final class Launcher {
		final Kind kind;
		final String palette;
		final CharSequence title;
		final CharSequence subtitle;
		@DrawableRes final int icon;
		@Nullable final StreamingServices.Service service;

		private Launcher(Kind kind, String palette, CharSequence title, CharSequence subtitle,
				int icon, @Nullable StreamingServices.Service service) {
			this.kind = kind;
			this.palette = palette;
			this.title = title;
			this.subtitle = subtitle;
			this.icon = icon;
			this.service = service;
		}

		@Nullable
		String packageName() {
			return (service == null) ? null : service.packageName;
		}
	}

	private HomeLaunchers() {
	}

	/** Netflix, Prime Video, YouTube Music and Spotify, in home order. */
	static List<Launcher> services(Context ctx) {
		List<Launcher> list = new ArrayList<>(4);
		String movies = ctx.getString(R.string.boreal_tile_movies);
		String music = ctx.getString(R.string.boreal_tile_music);
		StreamingServices.Service netflix = StreamingServices.ALL.get(0);
		StreamingServices.Service prime = StreamingServices.ALL.get(1);
		StreamingServices.Service ytMusic = StreamingServices.MUSIC.get(0);
		StreamingServices.Service spotify = StreamingServices.MUSIC.get(1);
		list.add(new Launcher(Kind.SERVICE, TilePalette.NETFLIX, netflix.name, movies,
				R.drawable.boreal_ic_film, netflix));
		list.add(new Launcher(Kind.SERVICE, TilePalette.PRIME, prime.name, movies,
				R.drawable.boreal_ic_film, prime));
		list.add(new Launcher(Kind.SERVICE, TilePalette.YT_MUSIC, ytMusic.name, music,
				R.drawable.boreal_ic_music, ytMusic));
		list.add(new Launcher(Kind.SERVICE, TilePalette.SPOTIFY, spotify.name, music,
				R.drawable.boreal_ic_music, spotify));
		return list;
	}

	/** The Harita tile: opens the maps app (Android Auto's map in the car) through CarIntents. */
	static Launcher map(Context ctx) {
		return new Launcher(Kind.MAP, TilePalette.ROUTE, ctx.getString(R.string.boreal_tile_map),
				ctx.getString(R.string.boreal_tile_map_sub), R.drawable.boreal_ic_route, null);
	}

	/** Not on the home screen any more (Android Auto's own maps shows in the car); kept to restore. */
	static Launcher routes(Context ctx) {
		return new Launcher(Kind.ROUTES, TilePalette.ROUTE, ctx.getString(R.string.boreal_tile_routes),
				ctx.getString(R.string.boreal_tile_routes_sub), R.drawable.boreal_ic_route, null);
	}

	static Launcher child(Context ctx) {
		return new Launcher(Kind.CHILD, TilePalette.KID, ctx.getString(R.string.child_mode),
				ctx.getString(R.string.boreal_tile_child_sub), R.drawable.boreal_ic_kid, null);
	}
}
