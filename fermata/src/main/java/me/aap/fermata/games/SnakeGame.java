package me.aap.fermata.games;

import java.util.ArrayDeque;
import java.util.Random;

/** Snake on a walled grid. Cells are numbered row by row. */
final class SnakeGame {
	final int width;
	final int height;
	private final Random random;
	/** Head first. */
	final ArrayDeque<Integer> body = new ArrayDeque<>();
	private final ArrayDeque<Direction> turns = new ArrayDeque<>();
	private Direction heading;
	private int food;
	private int score;
	private boolean over;

	SnakeGame(int width, int height, Random random) {
		this.width = width;
		this.height = height;
		this.random = random;
		reset();
	}

	void reset() {
		body.clear();
		turns.clear();
		heading = Direction.RIGHT;
		score = 0;
		over = false;
		int head = (height / 2) * width + width / 2;
		for (int i = 0; i < 3; i++) body.addLast(head - i);
		placeFood();
	}

	/** Queues up to two turns, so quick taps are not lost; reversing is ignored. */
	void turn(Direction d) {
		Direction last = turns.isEmpty() ? heading : turns.peekLast();
		if ((turns.size() < 2) && (d != last) && !d.isOpposite(last)) turns.addLast(d);
	}

	void step() {
		if (over) return;
		if (!turns.isEmpty()) heading = turns.pollFirst();
		int head = body.peekFirst();
		int x = head % width + heading.dx;
		int y = head / width + heading.dy;
		if ((x < 0) || (y < 0) || (x >= width) || (y >= height)) {
			over = true;
			return;
		}
		int next = y * width + x;
		boolean eats = next == food;
		// The tail moves away in the same step, unless the snake is growing.
		Integer tail = eats ? null : body.pollLast();
		if (body.contains(next)) {
			if (tail != null) body.addLast(tail);
			over = true;
			return;
		}
		body.addFirst(next);
		if (eats) {
			score++;
			placeFood();
		}
	}

	/** -1 when the snake fills the whole board. */
	int food() {
		return food;
	}

	void setFood(int cell) {
		food = cell;
	}

	int score() {
		return score;
	}

	boolean isOver() {
		return over;
	}

	private void placeFood() {
		int free = width * height - body.size();
		if (free <= 0) {
			food = -1;
			over = true;
			return;
		}
		int pick = random.nextInt(free);
		for (int i = 0; i < width * height; i++) {
			if (!body.contains(i) && (pick-- == 0)) {
				food = i;
				return;
			}
		}
	}
}
