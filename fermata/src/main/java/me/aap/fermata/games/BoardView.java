package me.aap.fermata.games;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;

/** A grid of square cells, as large as fits, that reports taps and swipes. */
@SuppressLint("ViewConstructor")
abstract class BoardView extends View {
	static final int TILE = 0xFF2F5D4A;
	static final int TILE_DARK = 0xFF1B3A2E;
	static final int ACCENT = 0xFFE8C77A;
	static final int TEXT = 0xFFF4F0E4;
	final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final RectF rect = new RectF();
	private final int columns;
	private final int rows;
	private float cell;
	private float left;
	private float top;
	private float downX;
	private float downY;

	BoardView(Context ctx, int columns, int rows) {
		super(ctx);
		this.columns = columns;
		this.rows = rows;
		paint.setTextAlign(Paint.Align.CENTER);
		paint.setTypeface(Typeface.DEFAULT_BOLD);
	}

	abstract void drawCell(Canvas canvas, int index, RectF area);

	void onTap(int index) {
	}

	void onSwipe(Direction d) {
	}

	@Override
	protected void onDraw(@NonNull Canvas canvas) {
		cell = Math.min((float) getWidth() / columns, (float) getHeight() / rows);
		left = (getWidth() - cell * columns) / 2;
		top = (getHeight() - cell * rows) / 2;
		for (int i = 0; i < columns * rows; i++) {
			float x = left + (i % columns) * cell;
			float y = top + (i / columns) * cell;
			float gap = cell * 0.04f;
			rect.set(x + gap, y + gap, x + cell - gap, y + cell - gap);
			drawCell(canvas, i, rect);
		}
	}

	void fill(Canvas canvas, RectF area, int color) {
		paint.setStyle(Paint.Style.FILL);
		paint.setColor(color);
		float r = area.width() * 0.12f;
		canvas.drawRoundRect(area, r, r, paint);
	}

	void label(Canvas canvas, RectF area, String text, int color, float scale) {
		paint.setStyle(Paint.Style.FILL);
		paint.setColor(color);
		paint.setTextSize(area.height() * scale);
		canvas.drawText(text, area.centerX(),
				area.centerY() - (paint.ascent() + paint.descent()) / 2, paint);
	}

	@SuppressLint("ClickableViewAccessibility")
	@Override
	public boolean onTouchEvent(MotionEvent e) {
		switch (e.getActionMasked()) {
			case MotionEvent.ACTION_DOWN -> {
				downX = e.getX();
				downY = e.getY();
				if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
			}
			case MotionEvent.ACTION_UP -> {
				float dx = e.getX() - downX;
				float dy = e.getY() - downY;
				float min = 32 * getResources().getDisplayMetrics().density;
				if (Math.max(Math.abs(dx), Math.abs(dy)) >= min) {
					if (Math.abs(dx) > Math.abs(dy)) onSwipe(dx > 0 ? Direction.RIGHT : Direction.LEFT);
					else onSwipe(dy > 0 ? Direction.DOWN : Direction.UP);
				} else if (cell > 0) {
					int x = (int) Math.floor((e.getX() - left) / cell);
					int y = (int) Math.floor((e.getY() - top) / cell);
					if ((x >= 0) && (y >= 0) && (x < columns) && (y < rows)) onTap(y * columns + x);
				}
			}
			default -> {
			}
		}
		return true;
	}
}
