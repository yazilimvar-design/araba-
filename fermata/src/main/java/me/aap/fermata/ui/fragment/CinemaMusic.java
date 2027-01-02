package me.aap.fermata.ui.fragment;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import me.aap.fermata.R;
import me.aap.fermata.media.sound.PageMusic;
import me.aap.fermata.media.sound.PageMusic.Shelf;
import me.aap.fermata.media.sound.PageMusic.Tile;
import me.aap.fermata.ui.activity.BorealTheme;

/**
 * YouTube Music on the car screen, the owner's choice of 2 Jan 2027: dark like the page of YouTube, large covers
 * that scroll down, what he hears again and again first, and the song that plays along the bottom. The official page
 * goes on working under it; this only shows its lists and presses what was chosen.
 */
@SuppressLint("ViewConstructor")
final class CinemaMusic extends FrameLayout implements PageMusic.TileScreen {
	interface Host {
		/** Something was chosen: the road may come soon. */
		void onTileChosen();

		/** The site itself is wanted, to sign in or to search. */
		void onSiteWanted();
	}

	static final int DARK = 0xFF0F0F0F;
	static final int COLUMN_DARK = 0xFF0A0C0E;
	private static final int TOP = 48;
	private static final int HEAD = 50;
	private static final int BAR = 78;
	/** A cover with the room around it is about this wide. */
	private static final int COVER = 210;
	private static final long HOLD = 20_000L;
	private static final long NO_ANSWER = 20_000L;
	private final Host host;
	private final Map<Shelf, TextView> tabs = new EnumMap<>(Shelf.class);
	private final LinearLayout head;
	private final RecyclerView row;
	private final Tiles adapter = new Tiles();
	private final TextView note;
	private final ProgressBar progress;
	private final LinearLayout bar;
	private final ImageView nowCover;
	private final TextView nowTitle;
	private final TextView nowBy;
	private final ImageView play;
	private int accent;
	private final GridLayoutManager grid;
	private final View line;
	private Shelf shelf = Shelf.AGAIN;
	private List<Tile> tiles = List.of();
	/** The owner chose the list himself, so an empty one stays open. */
	private boolean chosen;
	private boolean asked;
	private boolean siteOnTouch;
	/** A spoken song is looked for on the page: the lists would lead the page away from it. */
	private long holdUntil;
	private final Runnable endHold = () -> {
		holdUntil = 0;
		if ((getVisibility() == VISIBLE) && !asked) load(shelf);
	};
	private String coverOf = "";

	/** @param side room at the left for the column of keys */
	CinemaMusic(Context ctx, Context words, int accent, int side, Host host) {
		super(ctx);
		this.host = host;
		this.accent = accent;
		setId(R.id.cinema_music);
		setClickable(true);

		setBackgroundColor(DARK);
		TextView name = CinemaMenu.text(ctx, 21, Typeface.BOLD);
		name.setText(words.getString(R.string.cinema_music_title));
		name.setGravity(Gravity.CENTER_VERTICAL);
		LayoutParams k = new LayoutParams(LayoutParams.WRAP_CONTENT, dp(TOP), Gravity.TOP | Gravity.START);
		k.leftMargin = side + dp(20);
		addView(name, k);
		ImageView search = key(ctx, R.drawable.search, words.getString(R.string.cinema_music_search), 12, host::onSiteWanted);
		search.setId(R.id.cinema_music_search);
		LayoutParams q = new LayoutParams(dp(54), dp(54), Gravity.TOP | Gravity.END);
		q.setMargins(0, 0, dp(14), 0);
		addView(search, q);

		head = new LinearLayout(ctx);
		head.setGravity(Gravity.CENTER_VERTICAL);
		tab(Shelf.AGAIN, words.getString(R.string.music_again));
		tab(Shelf.YOU, words.getString(R.string.music_you));
		tab(Shelf.LISTS, words.getString(R.string.music_lists));
		tab(Shelf.NEXT, words.getString(R.string.music_next));
		LayoutParams h = new LayoutParams(LayoutParams.WRAP_CONTENT, dp(HEAD), Gravity.TOP | Gravity.START);
		h.leftMargin = side + dp(18);
		h.topMargin = dp(TOP);
		addView(head, h);

		row = new RecyclerView(ctx);
		row.setId(R.id.cinema_music_row);
		grid = new GridLayoutManager(ctx, 5);
		row.setLayoutManager(grid);
		row.setAdapter(adapter);
		row.setItemAnimator(null);
		row.setClipToPadding(false);
		row.setPadding(0, 0, 0, dp(BAR + 12));
		row.setVerticalScrollBarEnabled(false);
		LayoutParams r = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
		r.setMargins(side + dp(12), dp(TOP + HEAD + 2), dp(12), 0);
		addView(row, r);

		note = CinemaMenu.text(ctx, 19, Typeface.NORMAL);
		note.setMaxLines(4);
		note.setGravity(Gravity.CENTER);
		note.setPadding(dp(24), dp(14), dp(24), dp(14));
		note.setBackground(CinemaMenu.keyBackground(ctx, 0x1FFFFFFF, 20));
		note.setVisibility(GONE);
		note.setOnClickListener(v -> {
			if (siteOnTouch) host.onSiteWanted();
			else load(shelf);
		});
		LayoutParams n = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER);
		n.setMargins(side, 0, dp(16), dp(14));
		addView(note, n);
		progress = new ProgressBar(ctx);
		LayoutParams p = new LayoutParams(dp(56), dp(56), Gravity.CENTER);
		p.setMargins(side, 0, 0, dp(14));
		addView(progress, p);

		bar = new LinearLayout(ctx);
		bar.setGravity(Gravity.CENTER_VERTICAL);
		bar.setPadding(dp(22), 0, dp(20), 0);
		bar.setBackgroundColor(0xFF1D1F22);
		bar.setClickable(true);
		nowCover = new ImageView(ctx);
		nowCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
		round(nowCover, 10);
		bar.addView(nowCover, new LinearLayout.LayoutParams(dp(54), dp(54)));
		LinearLayout texts = new LinearLayout(ctx);
		texts.setOrientation(LinearLayout.VERTICAL);
		texts.setPadding(dp(14), 0, dp(10), 0);
		nowTitle = CinemaMenu.text(ctx, 20, Typeface.BOLD);
		nowBy = CinemaMenu.text(ctx, 15, Typeface.NORMAL);
		nowBy.setTextColor(0xFFB9CDC4);
		texts.addView(nowTitle);
		texts.addView(nowBy);
		bar.addView(texts, new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1F));
		bar.addView(key(ctx, R.drawable.prev, words.getString(R.string.prev), 11, PageMusic::previous), size(56));
		play = key(ctx, R.drawable.play, words.getString(R.string.play), 14, () -> {
			if (PageMusic.isPlaying()) PageMusic.pause();
			else PageMusic.play();
		});
		play.setImageTintList(ColorStateList.valueOf(0xFF07130E));
		play.setBackground(CinemaMenu.keyBackground(ctx, 0xFFF4F8F6, 30));
		bar.addView(play, size(60));
		bar.addView(key(ctx, R.drawable.next, words.getString(R.string.next), 11, PageMusic::next), size(56));
		LayoutParams b = new LayoutParams(LayoutParams.MATCH_PARENT, dp(BAR), Gravity.BOTTOM);
		b.leftMargin = side;
		addView(bar, b);
		line = new View(ctx);
		line.setBackgroundColor(0xFFFF0033);
		line.setPivotX(0);
		line.setScaleX(0);
		LayoutParams l = new LayoutParams(LayoutParams.MATCH_PARENT, dp(3), Gravity.BOTTOM);
		l.setMargins(side, 0, 0, dp(BAR - 3));
		addView(line, l);
		setAccent(accent);
	}

	private LinearLayout.LayoutParams size(int dp) {
		LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(dp), dp(dp));
		p.setMarginStart(dp(10));
		return p;
	}

	private ImageView key(Context ctx, int icon, CharSequence label, int pad, Runnable action) {
		ImageView v = new ImageView(ctx);
		v.setImageResource(icon);
		v.setImageTintList(ColorStateList.valueOf(0xFFF4F8F6));
		v.setBackground(CinemaMenu.keyBackground(ctx, 0, 28));
		v.setPadding(dp(pad), dp(pad), dp(pad), dp(pad));
		v.setFocusable(true);
		v.setContentDescription(label);
		v.setOnClickListener(x -> action.run());
		return v;
	}

	private void tab(Shelf s, CharSequence label) {
		TextView t = CinemaMenu.text(getContext(), 18, Typeface.NORMAL);
		t.setText(label);
		t.setGravity(Gravity.CENTER);
		t.setPadding(dp(16), 0, dp(16), 0);
		t.setFocusable(true);
		t.setOnClickListener(v -> {
			chosen = true;
			load(s);
		});
		LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, dp(42));
		p.setMarginEnd(dp(10));
		head.addView(t, p);
		tabs.put(s, t);
	}

	void setAccent(int accent) {
		this.accent = accent;
		progress.setIndeterminateTintList(ColorStateList.valueOf(accent));
		paintTabs();
		adapter.notifyDataSetChanged();
	}

	private void paintTabs() {
		for (Map.Entry<Shelf, TextView> e : tabs.entrySet()) {
			boolean on = e.getKey() == shelf;
			TextView t = e.getValue();
			t.setSelected(on);
			t.setTextColor(on ? DARK : 0xFFF1F1F1);
			t.setBackground(CinemaMenu.keyBackground(getContext(), on ? 0xFFF1F1F1 : 0xFF272727, 11));
			t.setPadding(dp(16), 0, dp(16), 0);
		}
	}

	/** Comes to the screen, or goes. */
	void show(boolean on) {
		int wanted = on ? VISIBLE : GONE;
		if (getVisibility() == wanted) return;
		setVisibility(wanted);
		removeCallbacks(giveUp);
		removeCallbacks(walk);
		if (!on) return;
		if (!PageMusic.isOpen()) postDelayed(giveUp, NO_ANSWER);
		refreshSong();
		// The next songs change by themselves, the other lists only with the page.
		if (!asked || (shelf == Shelf.NEXT)) load(shelf);
	}

	/** Another visit of the site starts with what is heard again and again. */
	void reset() {
		shelf = Shelf.AGAIN;
		chosen = asked = false;
		tiles = List.of();
		paintTabs();
		adapter.notifyDataSetChanged();
	}

	/** The page can not be read on this phone, or it is not there: its own face is better than a wheel. */
	private final Runnable giveUp = this::giveUp;

	private void giveUp() {
		if (!PageMusic.isOpen() && (getVisibility() == VISIBLE)) host.onSiteWanted();
	}

	void hold() {
		reset();
		holdUntil = SystemClock.elapsedRealtime() + HOLD;
		removeCallbacks(endHold);
		postDelayed(endHold, HOLD);
	}

	private void load(Shelf s) {
		if (s != shelf) {
			tiles = List.of();
			adapter.notifyDataSetChanged();
		}
		shelf = s;
		paintTabs();
		note.setVisibility(GONE);
		progress.setVisibility(tiles.isEmpty() ? VISIBLE : GONE);
		if (!PageMusic.isOpen() || (holdUntil != 0)) return;
		asked = true;
		PageMusic.loadTiles(s);
	}

	@Override
	public void onPageOpened() {
		// A new document knows none of the old tiles.
		asked = false;
		tiles = List.of();
		adapter.notifyDataSetChanged();
		if (getVisibility() == VISIBLE) load(shelf);
	}

	@Override
	public void onTiles(@NonNull Shelf s, @NonNull List<Tile> list, boolean signedIn) {
		if (s != shelf) return;
		if (list.isEmpty() && (s == Shelf.AGAIN) && signedIn && !chosen) {
			load(Shelf.YOU);
			return;
		}
		boolean first = tiles.isEmpty();
		tiles = list;
		adapter.notifyDataSetChanged();
		progress.setVisibility(GONE);
		boolean own = (s == Shelf.AGAIN) || (s == Shelf.LISTS);
		siteOnTouch = list.isEmpty() && own && !signedIn;
		note.setText(siteOnTouch ? R.string.music_sign_in :
				(s == Shelf.NEXT) ? R.string.music_nothing_next : R.string.music_empty);
		note.setVisibility(list.isEmpty() ? VISIBLE : GONE);
		if (s == Shelf.NEXT) {
			for (int i = 0; first && (i < list.size()); i++) if (list.get(i).on()) row.scrollToPosition(i);
		} else if (first) {
			row.scrollToPosition(0);
		}
	}

	@Override
	public void onPicture(@NonNull String key) {
		for (int i = 0; i < tiles.size(); i++) if (key.equals(tiles.get(i).picture())) adapter.notifyItemChanged(i);
	}

	private final Runnable walk = this::walk;

	/** How far the song is: the red line, and the time beside the artist. */
	private void walk() {
		removeCallbacks(walk);
		PageMusic.Song s = PageMusic.song();
		if ((s == null) || (getVisibility() != VISIBLE)) {
			line.setScaleX(0);
			return;
		}
		boolean runs = PageMusic.isPlaying();
		long at = s.spot() + (runs ? (SystemClock.elapsedRealtime() - s.at()) / 1000 : 0);
		if (s.seconds() > 0) at = Math.min(at, s.seconds());
		line.setScaleX((s.seconds() > 0) ? (float) at / s.seconds() : 0);
		String by = (s.seconds() <= 0) ? s.by() : (s.by().isEmpty() ? "" : s.by() + " • ") +
				CinemaPolicy.time(at * 1000) + " / " + CinemaPolicy.time(s.seconds() * 1000L);
		if (!by.contentEquals(nowBy.getText())) nowBy.setText(by);
		if (runs) postDelayed(walk, 1000);
	}

	/** The line along the bottom. */
	void refreshSong() {
		if ((holdUntil != 0) && PageMusic.isPlaying()) {
			removeCallbacks(endHold);
			endHold.run();
		}
		PageMusic.Song s = PageMusic.song();
		int wanted = (s == null) ? INVISIBLE : VISIBLE;
		if (bar.getVisibility() != wanted) bar.setVisibility(wanted);
		if (s == null) {
			walk();
			return;
		}
		if (!s.title().contentEquals(nowTitle.getText())) nowTitle.setText(s.title());
		walk();
		int icon = PageMusic.isPlaying() ? R.drawable.pause : R.drawable.play;
		if (!Integer.valueOf(icon).equals(play.getTag())) {
			play.setTag(icon);
			play.setImageResource(icon);
		}
		String c = PageMusic.cover();
		if (c.equals(coverOf)) return;
		coverOf = c;
		Bitmap b = null;
		int comma = c.indexOf(',');
		if (comma > 0) {
			byte[] data = Base64.decode(c.substring(comma + 1), Base64.DEFAULT);
			b = BitmapFactory.decodeByteArray(data, 0, data.length);
		}
		nowCover.setImageBitmap(b);
	}

	@Override
	protected void onSizeChanged(int w, int h, int oldw, int oldh) {
		super.onSizeChanged(w, h, oldw, oldh);
		int columns = columns(Math.round(row.getWidth() / getResources().getDisplayMetrics().density));
		if ((row.getWidth() == 0) || (columns == grid.getSpanCount())) return;
		post(() -> grid.setSpanCount(columns));
	}

	/** Covers side by side: as large as those of the drawing, never fewer than three. */
	static int columns(int widthDp) {
		return Math.max(3, Math.round(widthDp / (float) COVER));
	}

	private static void round(View v, int radius) {
		v.setOutlineProvider(new ViewOutlineProvider() {
			@Override
			public void getOutline(View x, Outline o) {
				o.setRoundRect(0, 0, x.getWidth(), x.getHeight(), radius * x.getResources().getDisplayMetrics().density);
			}
		});
		v.setClipToOutline(true);
	}

	private int dp(int value) {
		return Math.round(value * getResources().getDisplayMetrics().density);
	}

	private final class Tiles extends RecyclerView.Adapter<Holder> {
		@NonNull
		@Override
		public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
			return new Holder(new LinearLayout(parent.getContext()));
		}

		@Override
		public void onBindViewHolder(@NonNull Holder h, int position) {
			h.bind(tiles.get(position));
		}

		@Override
		public int getItemCount() {
			return tiles.size();
		}
	}

	/** As high as the column is wide. */
	private static final class Square extends ImageView {
		Square(Context ctx) {
			super(ctx);
		}

		@Override
		protected void onMeasure(int w, int h) {
			super.onMeasure(w, w);
		}
	}

	private final class Holder extends RecyclerView.ViewHolder {
		private final FrameLayout frame;
		private final ImageView art;
		private final TextView title;
		private final TextView by;
		@Nullable private Tile tile;

		Holder(LinearLayout v) {
			super(v);
			Context ctx = v.getContext();
			v.setOrientation(LinearLayout.VERTICAL);
			v.setFocusable(true);
			v.setBackground(CinemaMenu.keyBackground(ctx, 0, 16));
			frame = new FrameLayout(ctx);
			frame.setPadding(dp(4), dp(4), dp(4), dp(4));
			art = new Square(ctx);
			art.setBackgroundColor(0x1FFFFFFF);
			round(art, 14);
			frame.addView(art, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
			v.setPadding(dp(4), dp(2), dp(4), dp(10));
			v.setLayoutParams(new RecyclerView.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
			v.addView(frame, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
			title = CinemaMenu.text(ctx, 17, Typeface.BOLD);
			title.setPadding(dp(5), dp(3), dp(4), 0);
			by = CinemaMenu.text(ctx, 14, Typeface.NORMAL);
			by.setTextColor(0xFFB9CDC4);
			by.setPadding(dp(5), 0, dp(4), 0);
			v.addView(title);
			v.addView(by);
			v.setOnClickListener(x -> {
				Tile t = tile;
				if (t == null) return;
				PageMusic.openTile(t.id());
				host.onTileChosen();
			});
		}

		void bind(Tile t) {
			tile = t;
			title.setText(t.title());
			by.setText(t.by());
			itemView.setContentDescription(t.title());
			if (t.on()) {
				GradientDrawable ring = new GradientDrawable();
				ring.setCornerRadius(dp(18));
				ring.setStroke(dp(3), accent);
				frame.setBackground(ring);
			} else {
				frame.setBackground(null);
			}
			Bitmap b = PageMusic.picture(t.picture());
			art.setImageTintList((b == null) ? ColorStateList.valueOf(0x66FFFFFF) : null);
			art.setScaleType((b == null) ? ImageView.ScaleType.CENTER : ImageView.ScaleType.CENTER_CROP);
			if (b == null) art.setImageResource(R.drawable.boreal_ic_music);
			else art.setImageBitmap(b);
		}
	}
}
