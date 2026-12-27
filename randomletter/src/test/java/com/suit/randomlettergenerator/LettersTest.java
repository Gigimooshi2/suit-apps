package com.suit.randomlettergenerator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class LettersTest {

    private static final String[] LANGUAGES = {"es", "de", "ru", "uk", "iw", "ar", "tr", "pl", "ro", "vi", "ja", "ko", "th"};
    private static final int[] SIZES = {27, 29, 33, 33, 22, 28, 29, 32, 31, 29, 46, 24, 44};

    @Test public void everyAlphabetHasItsLettersOnce() {
        for (int i = 0; i < LANGUAGES.length; i++) {
            Alphabet a = Alphabet.of(LANGUAGES[i]);
            List<String> all = a.pool(Alphabet.ALL);
            assertEquals(LANGUAGES[i], SIZES[i], all.size());
            assertEquals(LANGUAGES[i], SIZES[i], new HashSet<>(all).size());
            for (char v : a.vowels.toCharArray()) assertTrue(LANGUAGES[i] + v, a.letters.indexOf(v) >= 0);
        }
        assertEquals(26, Alphabet.ENGLISH.pool(Alphabet.ALL).size());
        assertNull(Alphabet.of("en"));
        assertNull(Alphabet.of("nl"));
    }

    @Test public void vowelsAndConsonants() {
        assertEquals(Arrays.asList("A", "E", "I", "O", "U"), Alphabet.ENGLISH.pool(Alphabet.VOWELS));
        assertEquals(21, Alphabet.ENGLISH.pool(Alphabet.CONSONANTS).size());
        assertEquals(10, Alphabet.of("ru").pool(Alphabet.VOWELS).size());
        assertEquals(21, Alphabet.of("ru").pool(Alphabet.CONSONANTS).size());  // without the two signs
        assertEquals(22, Alphabet.of("uk").pool(Alphabet.CONSONANTS).size());
        assertEquals(22, Alphabet.of("iw").pool(Alphabet.VOWELS).size());      // no such choice: all letters
    }

    @Test public void smallLetters() {
        assertEquals("q", Alphabet.ENGLISH.small("Q"));
        assertEquals("\u0131", Alphabet.of("tr").small("I"));
        assertEquals("i", Alphabet.of("tr").small("\u0130"));
        assertTrue(Alphabet.of("ru").hasSmall());
        assertFalse(Alphabet.of("iw").hasSmall());
        assertFalse(Alphabet.of("ja").hasSmall());
        assertEquals("A\u2013Z (26)", Alphabet.ENGLISH.name());
    }

    @Test public void withoutRepeatsEveryLetterComesOnce() {
        Draw d = new Draw(new Random(1));
        List<String> pool = Alphabet.ENGLISH.pool(Alphabet.ALL);
        HashSet<String> seen = new HashSet<>();
        for (int i = 0; i < 8; i++) {
            List<String> three = d.next(pool, 3, true);
            assertEquals(3, three.size());
            for (String s : three) assertTrue(seen.add(s));
        }
        assertEquals(2, d.leftCount(pool));
        assertEquals(2, d.next(pool, 3, true).size());   // only two were left
        assertEquals(0, d.leftCount(pool));
        assertEquals(3, d.next(pool, 3, true).size());   // starts again
        assertEquals(23, d.leftCount(pool));
    }

    @Test public void allLettersAreAboutEquallyLikely() {
        Draw d = new Draw(new Random(7));
        List<String> pool = Alphabet.ENGLISH.pool(Alphabet.ALL);
        Map<String, Integer> times = new HashMap<>();
        for (String s : d.next(pool, 260000, false)) times.merge(s, 1, Integer::sum);
        assertEquals(26, times.size());
        for (Map.Entry<String, Integer> e : times.entrySet()) assertEquals(e.getKey(), 10000, e.getValue(), 500);
        assertEquals(26, d.leftCount(pool));             // repeats allowed: nothing is used up
    }
}
