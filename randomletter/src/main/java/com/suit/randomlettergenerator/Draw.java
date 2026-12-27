package com.suit.randomlettergenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Draws letters. With "no repeats" every letter comes once before any comes again. */
final class Draw {

    private final Random random;
    /** The letters already drawn, in the order they came; only used without repeats. */
    final StringBuilder used = new StringBuilder();

    Draw(Random random) { this.random = random; }

    private List<String> left(List<String> pool) {
        List<String> left = new ArrayList<>();
        for (String s : pool) if (used.indexOf(s) < 0) left.add(s);
        return left;
    }

    int leftCount(List<String> pool) { return left(pool).size(); }

    void startAgain() { used.setLength(0); }

    /** Up to count letters: fewer when only fewer are left. After the last one the next draw starts again. */
    List<String> next(List<String> pool, int count, boolean noRepeats) {
        List<String> out = new ArrayList<>();
        if (!noRepeats) {
            for (int i = 0; i < count; i++) out.add(pool.get(random.nextInt(pool.size())));
            return out;
        }
        List<String> left = left(pool);
        if (left.isEmpty()) {
            startAgain();
            left = left(pool);
        }
        while (out.size() < count && !left.isEmpty()) {
            String s = left.remove(random.nextInt(left.size()));
            out.add(s);
            used.append(s);
        }
        return out;
    }
}
