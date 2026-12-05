package me.aap.fermata.games;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Random;

public class GameLogicTest {
	private static MergeGame merge(int... firstRow) {
		MergeGame g = new MergeGame(new Random(1));
		Arrays.fill(g.cells, 0);
		System.arraycopy(firstRow, 0, g.cells, 0, firstRow.length);
		return g;
	}

	@Test
	public void mergeJoinsEachTileOnceAndScores() {
		MergeGame g = merge(2, 2, 2, 2);
		assertTrue(g.move(Direction.LEFT));
		assertEquals(4, g.cells[0]);
		assertEquals(4, g.cells[1]);
		assertEquals(8, g.score());

		g = merge(4, 0, 2, 2);
		g.move(Direction.RIGHT);
		assertEquals(4, g.cells[3]);
		assertEquals(4, g.cells[2]);
	}

	@Test
	public void mergeIgnoresAMoveThatChangesNothing() {
		MergeGame g = merge(2, 4);
		int[] before = g.cells.clone();
		assertFalse(g.move(Direction.LEFT));
		assertFalse(g.move(Direction.UP));
		assertArrayEquals(before, g.cells);
	}

	@Test
	public void mergeIsOverOnlyWithoutSpaceOrPairs() {
		MergeGame g = merge();
		for (int i = 0; i < g.cells.length; i++) g.cells[i] = ((i / 4 + i) % 2 == 0) ? 2 : 4;
		assertTrue(g.isOver());
		g.cells[1] = g.cells[0];
		assertFalse(g.isOver());
	}

	@Test
	public void memoryKeepsPairsAndClosesMismatches() {
		MemoryGame g = new MemoryGame(new Random(2));
		int pair = -1;
		int other = -1;
		for (int i = 1; i < g.cards.length; i++) {
			if (g.cards[i] == g.cards[0]) pair = i;
			else other = i;
		}
		assertEquals(MemoryGame.Result.FIRST, g.open(0));
		assertEquals(MemoryGame.Result.IGNORED, g.open(0));
		assertEquals(MemoryGame.Result.MISMATCH, g.open(other));
		g.closeMismatch();
		assertFalse(g.isFaceUp(0));
		assertFalse(g.isFaceUp(other));
		g.open(0);
		assertEquals(MemoryGame.Result.MATCH, g.open(pair));
		assertTrue(g.isFound(0));
		assertEquals(2, g.turns());
	}

	@Test
	public void xoxDetectsTheWinnerAndAlternatesTheStarter() {
		TicTacToeGame g = new TicTacToeGame();
		for (int i : new int[]{0, 3, 1, 4, 2}) assertTrue(g.play(i));
		assertEquals(TicTacToeGame.X, g.winner());
		assertFalse(g.play(8));
		assertEquals(1, g.wins(TicTacToeGame.X));
		g.nextRound();
		assertEquals(TicTacToeGame.O, g.turn());
	}

	@Test
	public void xoxDraws() {
		TicTacToeGame g = new TicTacToeGame();
		for (int i : new int[]{0, 1, 2, 4, 3, 5, 7, 6, 8}) assertTrue(g.play(i));
		assertTrue(g.isOver());
		assertEquals(TicTacToeGame.EMPTY, g.winner());
	}

	@Test
	public void snakeGrowsIgnoresReversingAndDiesAtTheWall() {
		SnakeGame g = new SnakeGame(9, 9, new Random(3));
		int head = g.body.peekFirst();
		g.setFood(head + 1);
		g.turn(Direction.LEFT);
		g.step();
		assertEquals(head + 1, (int) g.body.peekFirst());
		assertEquals(4, g.body.size());
		assertEquals(1, g.score());
		g.setFood(0);
		for (int i = 0; i < 9; i++) g.step();
		assertTrue(g.isOver());
	}

	@Test
	public void snakeDiesWhenItRunsIntoItself() {
		SnakeGame g = new SnakeGame(9, 9, new Random(4));
		for (int i = 0; i < 2; i++) {
			g.setFood(g.body.peekFirst() + 1);
			g.step();
		}
		g.setFood(0);
		for (Direction d : new Direction[]{Direction.DOWN, Direction.LEFT, Direction.UP}) {
			g.turn(d);
			g.step();
		}
		assertTrue(g.isOver());
	}
}
