package me.aap.fermata.games;

import java.util.Random;

/** Pairs of hidden cards; two are opened per turn and stay open if they match. */
final class MemoryGame {
	static final int PAIRS = 8;

	enum Result { IGNORED, FIRST, MATCH, MISMATCH }

	private final Random random;
	final int[] cards = new int[PAIRS * 2];
	private final boolean[] found = new boolean[PAIRS * 2];
	private int first = -1;
	private int second = -1;
	private int turns;
	private int pairs;

	MemoryGame(Random random) {
		this.random = random;
		reset();
	}

	void reset() {
		for (int i = 0; i < cards.length; i++) {
			cards[i] = i / 2;
			found[i] = false;
		}
		for (int i = cards.length - 1; i > 0; i--) {
			int j = random.nextInt(i + 1);
			int t = cards[i];
			cards[i] = cards[j];
			cards[j] = t;
		}
		first = second = -1;
		turns = pairs = 0;
	}

	/** Opening a card while a wrong pair is still shown closes that pair first. */
	Result open(int i) {
		if (second >= 0) closeMismatch();
		if ((i < 0) || (i >= cards.length) || found[i] || (i == first)) return Result.IGNORED;
		if (first < 0) {
			first = i;
			return Result.FIRST;
		}
		turns++;
		if (cards[first] == cards[i]) {
			found[first] = found[i] = true;
			first = -1;
			pairs++;
			return Result.MATCH;
		}
		second = i;
		return Result.MISMATCH;
	}

	void closeMismatch() {
		if (second >= 0) first = second = -1;
	}

	boolean isFaceUp(int i) {
		return found[i] || (i == first) || (i == second);
	}

	boolean isFound(int i) {
		return found[i];
	}

	int turns() {
		return turns;
	}

	boolean isDone() {
		return pairs == PAIRS;
	}
}
