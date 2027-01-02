package me.aap.fermata.ui.fragment;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

import me.aap.fermata.R;
import me.aap.fermata.ui.fragment.CinemaPolicy.Source;

/**
 * The row of keys along the bottom of the car screen: what can be opened, and playback. Over the road
 * the tiles are large and have their names; under a page and over a video they are smaller, without words.
 */
@SuppressLint("ViewConstructor")
final class CinemaKeys extends HorizontalScrollView {
	private static final int WHITE = 0xFFF4F8F6;
	private final LinearLayout row;
	private final Map<Source, LinearLayout> keys = new EnumMap<>(Source.class);
	final ImageView back;
	final ImageView play;
	private final CinemaTile playTile;
	private boolean large = true;
	private boolean side;
	private int size;

	CinemaKeys(Context ctx, Context words, Consumer<Source> select, Runnable onBack, Runnable onPlay) {
		super(ctx);
		setHorizontalScrollBarEnabled(false);
		setOverScrollMode(OVER_SCROLL_NEVER);
		setFillViewport(true);
		setClipToPadding(false);
		setClipChildren(false);
		row = new LinearLayout(ctx);
		row.setGravity(Gravity.CENTER);
		row.setBaselineAligned(false);
		row.setClipChildren(false);
		row.setClipToPadding(false);
		addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
		back = plain(new CinemaTile(0xFF3A434A, 0xFF30383E, null), words.getString(R.string.cinema_back), onBack);
		back.setId(R.id.cinema_back_key);
		((CinemaTile) back.getDrawable()).setSign(CinemaTile.sign(ctx, R.drawable.boreal_ic_chevron, WHITE));
		back.setScaleX(-1);
		key(Source.TV, words.getString(R.string.addon_name_tv), R.drawable.cinema_key_tv, 0xFF2F9E83,
				0xFF268871, null, select);
		key(Source.RADIO, words.getString(R.string.addon_name_radio), R.drawable.cinema_key_radio, 0xFFE8964A,
				0xFFD98238, null, select).setId(R.id.cinema_radio_key);
		key(Source.YOUTUBE, "YouTube", R.drawable.cinema_key_youtube, 0xFFE5534B, 0xFFD4433C,
				HomeLaunchers.YOUTUBE_PACKAGE, select);
		page(Source.MUSIC, words.getString(R.string.cinema_music), R.drawable.cinema_key_music, 0xFFD9628F,
				0xFFC94F7E, select).setId(R.id.cinema_music_key);
		page(Source.NETFLIX, null, R.drawable.cinema_key_series, 0xFF22242A, 0xFF17181C, select);
		page(Source.PRIME, "Prime", R.drawable.cinema_key_ticket, 0xFF3F86D8, 0xFF3176C8, select);
		page(Source.TVPLUS, null, R.drawable.cinema_key_plus, 0xFF2C3440, 0xFF222934, select);
		page(Source.BEIN, "beIN", R.drawable.cinema_key_ball, 0xFF7A5CC0, 0xFF6B4DB0, select);
		key(Source.MAP, words.getString(R.string.cinema_map), R.drawable.cinema_key_map, 0xFF4FA46A, 0xFF41925B,
				null, select).setId(R.id.cinema_map_key);
		playTile = new CinemaTile(0xFFF4F6F7, 0xFFE6EAEC, null);
		play = plain(playTile, words.getString(R.string.play), onPlay);
		play.setVisibility(GONE);
		setPlaying(false);
	}

	private LinearLayout page(Source s, @Nullable String label, int sign, int top, int bottom,
			Consumer<Source> select) {
		StreamingServices.Service service = StreamingServices.of(s);
		return key(s, (label == null) ? service.name : label, sign, top, bottom, service.packageName, select);
	}

	private LinearLayout key(Source s, CharSequence label, int sign, int top, int bottom,
			@Nullable String brand, Consumer<Source> select) {
		Context ctx = getContext();
		LinearLayout key = new LinearLayout(ctx);
		key.setOrientation(LinearLayout.VERTICAL);
		key.setGravity(Gravity.CENTER_HORIZONTAL);
		key.setClipChildren(false);
		key.setClipToPadding(false);
		key.setFocusable(true);
		key.setContentDescription(label);
		key.setBackground(CinemaMenu.keyBackground(ctx, 0, 20));
		ImageView image = new ImageView(ctx);
		CinemaTile tile = new CinemaTile(top, bottom, CinemaTile.sign(ctx, sign, 0));
		tile.on(image);
		key.addView(image, new LinearLayout.LayoutParams(0, 0));
		TextView text = CinemaMenu.text(ctx, 17, Typeface.NORMAL);
		text.setText(label);
		text.setGravity(Gravity.CENTER);
		text.setIncludeFontPadding(false);
		text.setShadowLayer(4 * getResources().getDisplayMetrics().density, 0, 0, 0xB0000000);
		key.addView(text, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
		key.setOnClickListener(v -> select.accept(s));
		row.addView(key, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1F));
		keys.put(s, key);
		// The official app's own icon, when the app is on the phone.
		AppIcons.show(image, brand, (Consumer<android.graphics.drawable.Drawable>) tile::setApp);
		return key;
	}

	/** A tile without a name. */
	private ImageView plain(CinemaTile tile, CharSequence label, Runnable action) {
		ImageView view = new ImageView(getContext());
		tile.on(view);
		view.setFocusable(true);
		view.setContentDescription(label);
		view.setOnClickListener(v -> action.run());
		row.addView(view, new LinearLayout.LayoutParams(0, 0));
		return view;
	}

	void setPlaying(boolean playing) {
		int icon = playing ? R.drawable.pause : R.drawable.play;
		if (Integer.valueOf(icon).equals(play.getTag())) return;
		play.setTag(icon);
		playTile.setSign(CinemaTile.sign(getContext(), icon, 0xFF20282C));
	}

	void select(@Nullable Source s) {
		for (Map.Entry<Source, LinearLayout> e : keys.entrySet()) {
			boolean on = e.getKey() == s;
			LinearLayout key = e.getValue();
			key.setSelected(on);
			((CinemaTile) ((ImageView) key.getChildAt(0)).getDrawable()).setSelected(on);
			((TextView) key.getChildAt(1)).setTypeface(Typeface.create("sans-serif-medium",
					on ? Typeface.BOLD : Typeface.NORMAL));
		}
	}

	/** Moves the keys into a column of its own at the left, or back into the row. */
	void stand(@Nullable ViewGroup column) {
		boolean side = column != null;
		if (this.side == side) return;
		this.side = side;
		size = 0;
		((ViewGroup) row.getParent()).removeView(row);
		row.setOrientation(side ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
		row.setGravity(side ? Gravity.CENTER_HORIZONTAL : Gravity.CENTER);
		for (LinearLayout key : keys.values()) {
			key.setLayoutParams(side ? new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT) :
					new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1F));
		}
		(side ? column : this).addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
	}

	/** The size of the keys in the column, for a screen of this height in pixels. */
	void fitSide(int height) {
		float density = getResources().getDisplayMetrics().density;
		int wanted = Math.round(CinemaPolicy.sideTileDp(Math.round(height / density)) * density);
		if (wanted == size) return;
		size = wanted;
		for (LinearLayout key : keys.values()) {
			sized(key.getChildAt(0));
			key.getChildAt(1).setVisibility(GONE);
		}
		sized(back);
		sized(play);
	}

	/** @param room width of the row and {@code height} of the screen, both in pixels */
	void fit(boolean large, int room, int height) {
		float density = getResources().getDisplayMetrics().density;
		// Back and play are counted always: the keys must not jump when one of them appears.
		int dp = CinemaPolicy.tileDp(large, Math.round(room / density), Math.round(height / density),
				keys.size() + 2);
		int wanted = Math.round(dp * density);
		if ((wanted == size) && (this.large == large)) return;
		size = wanted;
		this.large = large;
		for (LinearLayout key : keys.values()) {
			sized(key.getChildAt(0));
			((TextView) key.getChildAt(1)).setTextSize((dp < 80) ? 13 : 18);
			key.getChildAt(1).setVisibility(large ? VISIBLE : GONE);
		}
		sized(back);
		sized(play);
	}

	private void sized(View v) {
		LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) v.getLayoutParams();
		p.width = p.height = size;
		// Beside tiles with a name below them.
		if ((v == back) || (v == play)) {
			p.gravity = side ? Gravity.CENTER_HORIZONTAL : large ? Gravity.TOP : Gravity.CENTER_VERTICAL;
		}
		v.setLayoutParams(p);
	}
}
