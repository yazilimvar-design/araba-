package me.aap.fermata.games;

import java.util.Random;

/** Sliding number puzzle on a 4x4 board: equal neighbours merge into their sum. */
final class MergeGame {
	static final int SIZE = 4;
	static final int GOAL = 2048;
	private final Random random;
	/** Row by row; zero is an empty cell. */
	final int[] cells = new int[SIZE * SIZE];
	private int score;

	MergeGame(Random random) {
		this.random = random;
		reset();
	}

	void reset() {
		java.util.Arrays.fill(cells, 0);
		score = 0;
		spawn();
		spawn();
	}

	int score() {
		return score;
	}

	/** Returns false, and changes nothing, if no tile can move that way. */
	boolean move(Direction d) {
		boolean moved = false;
		for (int line = 0; line < SIZE; line++) {
			int[] out = new int[SIZE];
			int n = 0;
			boolean mergeable = false;
			for (int i = 0; i < SIZE; i++) {
				int v = cells[index(d, line, i)];
				if (v == 0) continue;
				if (mergeable && (out[n - 1] == v)) {
					out[n - 1] += v;
					score += out[n - 1];
					mergeable = false;
				} else {
					out[n++] = v;
					mergeable = true;
				}
			}
			for (int i = 0; i < SIZE; i++) {
				int at = index(d, line, i);
				if (cells[at] != out[i]) moved = true;
				cells[at] = out[i];
			}
		}
		if (moved) spawn();
		return moved;
	}

	boolean isOver() {
		for (int y = 0; y < SIZE; y++) {
			for (int x = 0; x < SIZE; x++) {
				int v = cells[y * SIZE + x];
				if (v == 0) return false;
				if ((x + 1 < SIZE) && (cells[y * SIZE + x + 1] == v)) return false;
				if ((y + 1 < SIZE) && (cells[(y + 1) * SIZE + x] == v)) return false;
			}
		}
		return true;
	}

	boolean isWon() {
		for (int v : cells) {
			if (v >= GOAL) return true;
		}
		return false;
	}

	/** Cell number i of a line, counted from the edge the tiles slide towards. */
	private static int index(Direction d, int line, int i) {
		return switch (d) {
			case LEFT -> line * SIZE + i;
			case RIGHT -> line * SIZE + SIZE - 1 - i;
			case UP -> i * SIZE + line;
			case DOWN -> (SIZE - 1 - i) * SIZE + line;
		};
	}

	private void spawn() {
		int free = 0;
		for (int v : cells) {
			if (v == 0) free++;
		}
		if (free == 0) return;
		int pick = random.nextInt(free);
		for (int i = 0; i < cells.length; i++) {
			if ((cells[i] == 0) && (pick-- == 0)) {
				cells[i] = (random.nextInt(10) == 0) ? 4 : 2;
				return;
			}
		}
	}
}
