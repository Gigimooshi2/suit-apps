package com.suit.pingpongscore;

import java.util.ArrayList;

/** The rules of a table tennis match, kept apart from the screen so they can be tested on their own. */
final class Game {

    final int[] score = new int[2];
    final int[] games = new int[2];
    int target = 11;
    /** Who serves first in the current game. */
    int firstServer;
    /** Points of the current game in the order they were scored (0 or 1). */
    private final ArrayList<Integer> points = new ArrayList<>();

    /** The player who has won the current game, or -1 while it is still being played. */
    int winner() {
        for (int p = 0; p < 2; p++) {
            if (score[p] >= target && score[p] - score[1 - p] >= 2) return p;
        }
        return -1;
    }

    boolean deuce() {
        return winner() < 0 && score[0] >= target - 1 && score[1] >= target - 1 && score[0] == score[1];
    }

    /** Service changes every 2 points (every 5 in a game to 21), and after every point from 10-10 (20-20). */
    int server() {
        int total = score[0] + score[1];
        int block = target == 11 ? 2 : 5;
        int normal = 2 * (target - 1);
        int changes = total < normal ? total / block : normal / block + (total - normal);
        return (firstServer + changes) % 2;
    }

    void point(int p) {
        if (winner() >= 0) return;
        score[p]++;
        points.add(p);
        if (winner() == p) games[p]++;
    }

    /** Takes one point away from a player, for a point that was entered on the wrong side. */
    void minus(int p) {
        if (score[p] == 0) return;
        if (winner() == p) games[p]--;
        score[p]--;
        int i = points.lastIndexOf(p);
        if (i >= 0) points.remove(i);
    }

    boolean canUndo() {
        return !points.isEmpty();
    }

    void undo() {
        if (points.isEmpty()) return;
        minus(points.get(points.size() - 1));
    }

    /** Starts the next game: the other player serves first. */
    void nextGame() {
        if (winner() < 0) return;
        score[0] = score[1] = 0;
        points.clear();
        firstServer = 1 - firstServer;
    }

    void resetMatch() {
        score[0] = score[1] = games[0] = games[1] = 0;
        points.clear();
        firstServer = 0;
    }

    void toggleTarget() {
        if (score[0] == 0 && score[1] == 0) target = target == 11 ? 21 : 11;
    }

    void switchFirstServer() {
        if (score[0] == 0 && score[1] == 0) firstServer = 1 - firstServer;
    }

    /** "target,firstServer,games0,games1,points" where points is a string of 0s and 1s. */
    String save() {
        StringBuilder b = new StringBuilder();
        b.append(target).append(',').append(firstServer).append(',').append(games[0]).append(',').append(games[1]).append(',');
        for (int p : points) b.append(p);
        return b.toString();
    }

    void restore(String s) {
        try {
            String[] a = s.split(",", -1);
            if (a.length != 5) return;
            int t = Integer.parseInt(a[0]);
            int f = Integer.parseInt(a[1]);
            int g0 = Integer.parseInt(a[2]);
            int g1 = Integer.parseInt(a[3]);
            if ((t != 11 && t != 21) || (f != 0 && f != 1) || g0 < 0 || g1 < 0 || !a[4].matches("[01]*")) return;
            resetMatch();
            target = t;
            firstServer = f;
            games[0] = g0;
            games[1] = g1;
            for (char c : a[4].toCharArray()) {
                int p = c - '0';
                if (winner() >= 0) break;
                score[p]++;
                points.add(p);
            }
        } catch (NumberFormatException ignored) {
            // A damaged save starts a fresh match.
        }
    }
}
