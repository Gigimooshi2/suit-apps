package com.suit.pingpongscore;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GameTest {

    private static void play(Game g, String points) {
        for (char c : points.toCharArray()) g.point(c - '0');
    }

    @Test public void gameTo11IsWonAt11() {
        Game g = new Game();
        play(g, "00000000000");
        assertEquals(0, g.winner());
        assertEquals(1, g.games[0]);
        g.point(0);                       // ignored after the game is over
        assertEquals(11, g.score[0]);
    }

    @Test public void mustWinByTwo() {
        Game g = new Game();
        play(g, "01010101010101010101");   // 10-10
        assertTrue(g.deuce());
        g.point(0);                        // 11-10
        assertEquals(-1, g.winner());
        g.point(1);                        // 11-11
        assertTrue(g.deuce());
        play(g, "11");                     // 11-13
        assertEquals(1, g.winner());
        assertEquals(1, g.games[1]);
    }

    @Test public void serveChangesEveryTwoPointsThenEveryPoint() {
        Game g = new Game();
        assertEquals(0, g.server());
        play(g, "01");
        assertEquals(1, g.server());
        play(g, "01");
        assertEquals(0, g.server());
        play(g, "0101010101010101");       // 10-10
        assertEquals(0, g.server());
        g.point(0);
        assertEquals(1, g.server());
        g.point(1);
        assertEquals(0, g.server());
    }

    @Test public void gameTo21ChangesServeEveryFive() {
        Game g = new Game();
        g.toggleTarget();
        assertEquals(21, g.target);
        play(g, "0000");
        assertEquals(0, g.server());
        g.point(0);
        assertEquals(1, g.server());
        g.toggleTarget();                  // not allowed once points are scored
        assertEquals(21, g.target);
    }

    @Test public void undoTakesBackTheWin() {
        Game g = new Game();
        play(g, "00000000000");
        assertEquals(1, g.games[0]);
        g.undo();
        assertEquals(0, g.games[0]);
        assertEquals(10, g.score[0]);
        assertEquals(-1, g.winner());
        assertTrue(g.canUndo());
    }

    @Test public void minusFixesAWrongSide() {
        Game g = new Game();
        play(g, "0011");
        g.minus(0);
        assertEquals(1, g.score[0]);
        assertEquals(2, g.score[1]);
        g.minus(0); g.minus(0);            // never below zero
        assertEquals(0, g.score[0]);
    }

    @Test public void nextGameSwitchesFirstServer() {
        Game g = new Game();
        play(g, "00000000000");
        g.nextGame();
        assertEquals(0, g.score[0]);
        assertEquals(1, g.firstServer);
        assertEquals(1, g.games[0]);
        assertFalse(g.canUndo());
    }

    @Test public void saveAndRestore() {
        Game g = new Game();
        play(g, "0010110");
        g.games[1] = 2;
        Game h = new Game();
        h.restore(g.save());
        assertEquals(4, h.score[0]);
        assertEquals(3, h.score[1]);
        assertEquals(2, h.games[1]);
        assertEquals(g.server(), h.server());
        h.restore("nonsense");             // a damaged save changes nothing
        assertEquals(4, h.score[0]);
    }
}
