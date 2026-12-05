package me.aap.fermata.games;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;

import java.util.Random;

import me.aap.fermata.R;

final class SnakeScreen extends GameScreen {
	private static final int SIZE = 13;
	private final SnakeGame game = new SnakeGame(SIZE, SIZE, new Random());
	private BoardView board;
	private boolean running;

	SnakeScreen() {
		super(R.string.games_snake);
	}

	@Override
	BoardView createBoard(Context ctx) {
		return board = new BoardView(ctx, SIZE, SIZE) {
			@Override
			void drawCell(Canvas canvas, int i, RectF area) {
				Integer head = game.body.peekFirst();
				int color = ((head != null) && (head == i)) ? TEXT :
						game.body.contains(i) ? 0xFF76B58F :
								(i == game.food()) ? ACCENT : TILE_DARK;
				fill(canvas, area, color);
			}

			@Override
			void onSwipe(Direction d) {
				direction(d);
			}

			@Override
			void onTap(int i) {
				if (game.isOver()) return;
				running = !running;
				changed.run();
			}
		};
	}

	@Override
	boolean usesArrows() {
		return true;
	}

	@Override
	void direction(Direction d) {
		if (game.isOver()) return;
		game.turn(d);
		if (!running) {
			running = true;
			changed.run();
		}
	}

	@Override
	long tickMillis() {
		// Starts slowly and speeds up a little with every bite.
		return running ? Math.max(180L, 380L - game.score() * 8L) : 0;
	}

	@Override
	void tick() {
		if (!running) return;
		game.step();
		if (game.isOver()) running = false;
		changed.run();
	}

	@Override
	String status(Context ctx) {
		String score = ctx.getString(game.isOver() ? R.string.games_over_score : R.string.games_score,
				game.score());
		return (running || game.isOver()) ? score : score + '\n' + ctx.getString(R.string.games_snake_start);
	}

	@Override
	void restart() {
		running = false;
		game.reset();
		changed.run();
	}

	@Override
	void pause() {
		if (!running) return;
		running = false;
		if (board != null) board.invalidate();
	}
}
