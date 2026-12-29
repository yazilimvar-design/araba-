package me.aap.fermata.ui.fragment;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.PathShape;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * A matte tile with smooth corners in the manner of the icons on the owner's phone (his choice of
 * 29 Dec 2026): one calm colour with a plain white sign, or the whole icon of an installed app.
 * Around the tile there is room for the white line of the chosen key.
 */
final class CinemaTile extends Drawable {
	/** Free room on every side of the tile, as a share of the view. */
	static final float ROOM = 0.075F;
	private static final float SIGN = 0.56F;
	private static final double CURVE = 2 / 4.6;
	private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
	private final Path tile = new Path();
	private final Path ring = new Path();
	private final int top;
	private final int bottom;
	@Nullable private Drawable sign;
	@Nullable private Drawable app;
	private boolean selected;

	CinemaTile(int top, int bottom, @Nullable Drawable sign) {
		this.top = top;
		this.bottom = bottom;
		this.sign = sign;
		line.setStyle(Paint.Style.STROKE);
		line.setColor(0xFFFFFFFF);
	}

	/** Puts the tile on the view, with a soft shadow and an answer to the touch. */
	void on(ImageView view) {
		view.setImageDrawable(this);
		dress(view);
	}

	@SuppressLint("NewApi")
	static void dress(View view) {
		view.setElevation(5 * view.getResources().getDisplayMetrics().density);
		view.setOutlineProvider(new ViewOutlineProvider() {
			@Override
			public void getOutline(View v, Outline outline) {
				float room = v.getWidth() * ROOM;
				outline.setRoundRect(Math.round(room), Math.round(room), Math.round(v.getWidth() - room),
						Math.round(v.getHeight() - room), (v.getWidth() - 2 * room) * 0.27F);
			}
		});
		Path p = new Path();
		shape(p, 50, 50, 100 * (0.5F - ROOM));
		view.setForeground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), null,
				new ShapeDrawable(new PathShape(p, 100, 100))));
	}

	void setApp(@Nullable Drawable icon) {
		app = icon;
		place();
		invalidateSelf();
	}

	void setSign(@Nullable Drawable sign) {
		this.sign = sign;
		place();
		invalidateSelf();
	}

	void setSelected(boolean selected) {
		if (this.selected == selected) return;
		this.selected = selected;
		invalidateSelf();
	}

	@Override
	protected void onBoundsChange(@NonNull android.graphics.Rect bounds) {
		place();
	}

	private void place() {
		android.graphics.Rect b = getBounds();
		if (b.isEmpty()) return;
		float x = b.exactCenterX();
		float y = b.exactCenterY();
		float size = Math.min(b.width(), b.height());
		float r = size * (0.5F - ROOM);
		tile.rewind();
		shape(tile, x, y, r);
		line.setStrokeWidth(size * 0.032F);
		ring.rewind();
		shape(ring, x, y, size / 2 - size * 0.017F);
		paint.setShader(new LinearGradient(0, y - r, 0, y + r, top, bottom, Shader.TileMode.CLAMP));
		if (sign != null) square(sign, x, y, r * SIGN);
		if (app instanceof AdaptiveIconDrawable a) {
			// The two layers are half as large again as what is seen of them.
			if (a.getBackground() != null) square(a.getBackground(), x, y, r * 1.5F);
			if (a.getForeground() != null) square(a.getForeground(), x, y, r * 1.5F);
		} else if (app != null) {
			square(app, x, y, r);
		}
	}

	private static void square(Drawable d, float x, float y, float r) {
		d.setBounds(Math.round(x - r), Math.round(y - r), Math.round(x + r), Math.round(y + r));
	}

	/** A square whose sides run into its corners without a break. */
	private static void shape(Path p, float x, float y, float r) {
		for (int i = 0; i < 96; i++) {
			double a = 2 * Math.PI * i / 96;
			double c = Math.cos(a);
			double s = Math.sin(a);
			float px = x + (float) (Math.signum(c) * r * Math.pow(Math.abs(c), CURVE));
			float py = y + (float) (Math.signum(s) * r * Math.pow(Math.abs(s), CURVE));
			if (i == 0) p.moveTo(px, py);
			else p.lineTo(px, py);
		}
		p.close();
	}

	@Override
	public void draw(@NonNull Canvas canvas) {
		if (app instanceof AdaptiveIconDrawable a) {
			int save = canvas.save();
			canvas.clipPath(tile);
			if (a.getBackground() != null) a.getBackground().draw(canvas);
			if (a.getForeground() != null) a.getForeground().draw(canvas);
			canvas.restoreToCount(save);
		} else if (app != null) {
			int save = canvas.save();
			canvas.clipPath(tile);
			app.draw(canvas);
			canvas.restoreToCount(save);
		} else {
			canvas.drawPath(tile, paint);
			if (sign != null) sign.draw(canvas);
		}
		if (selected) canvas.drawPath(ring, line);
	}

	@Override
	public void setAlpha(int alpha) {
		paint.setAlpha(alpha);
	}

	@Override
	public void setColorFilter(@Nullable ColorFilter filter) {
		paint.setColorFilter(filter);
	}

	@Override
	public int getOpacity() {
		return PixelFormat.TRANSLUCENT;
	}

	/** A sign of its own colour, never shared with another view. */
	@Nullable
	static Drawable sign(Context ctx, int id, int color) {
		Drawable d = ctx.getDrawable(id);
		if (d == null) return null;
		d = d.mutate();
		if (color != 0) d.setTint(color);
		return d;
	}
}
