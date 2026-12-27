package com.suit.randomlettergenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The letters of an alphabet and which of them are vowels. No Android classes, so it can be unit tested. */
final class Alphabet {

    static final int ALL = 0, VOWELS = 1, CONSONANTS = 2;

    final String language, letters, vowels;
    private final String neither;

    private Alphabet(String language, String letters, String vowels, String neither) {
        this.language = language;
        this.letters = letters;
        this.vowels = vowels;
        this.neither = neither;
    }

    static final Alphabet ENGLISH = new Alphabet("en", "ABCDEFGHIJKLMNOPQRSTUVWXYZ", "AEIOU", "");

    /** Alphabets that differ from A to Z. Without vowels here means the app offers no vowel choice for it. */
    private static final Alphabet[] OTHERS = {
            new Alphabet("es", "ABCDEFGHIJKLMN\u00D1OPQRSTUVWXYZ", "AEIOU", ""),
            new Alphabet("de", "ABCDEFGHIJKLMNOPQRSTUVWXYZ\u00C4\u00D6\u00DC", "AEIOU\u00C4\u00D6\u00DC", ""),
            new Alphabet("ru", "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ", "АЕЁИОУЫЭЮЯ", "ЪЬ"),
            new Alphabet("uk", "АБВГҐДЕЄЖЗИІЇЙКЛМНОПРСТУФХЦЧШЩЬЮЯ", "АЕЄИІЇОУЮЯ", "Ь"),
            new Alphabet("he", "אבגדהוזחטיכלמנסעפצקרשת", "", ""),
            new Alphabet("ar", "ابتثجحخدذرزسشصضطظعغفقكلمنهوي", "", ""),
            new Alphabet("tr", "ABCÇDEFGĞHIİJKLMNOÖPRSŞTUÜVYZ", "AEIİOÖUÜ", ""),
            new Alphabet("pl", "AĄBCĆDEĘFGHIJKLŁMNŃOÓPRSŚTUWYZŹŻ", "AĄEĘIOÓUY", ""),
            new Alphabet("ro", "AĂÂBCDEFGHIÎJKLMNOPQRSȘTȚUVWXYZ", "AĂÂEIÎOU", ""),
            new Alphabet("vi", "AĂÂBCDĐEÊGHIKLMNOÔƠPQRSTUƯVXY", "AĂÂEÊIOÔƠUƯY", ""),
            new Alphabet("ja", "あいうえおかきくけこさしすせそたちつてとなにぬねのはひふへほまみむめもやゆよらりるれろわをん", "", ""),
            new Alphabet("ko", "ㄱㄴㄷㄹㅁㅂㅅㅇㅈㅊㅋㅌㅍㅎㅏㅑㅓㅕㅗㅛㅜㅠㅡㅣ", "ㅏㅑㅓㅕㅗㅛㅜㅠㅡㅣ", ""),
            new Alphabet("th", "กขฃคฅฆงจฉชซฌญฎฏฐฑฒณดตถทธนบปผฝพฟภมยรลวศษสหฬอฮ", "", ""),
    };

    /** The alphabet of this language when it differs from A to Z, else null. */
    static Alphabet of(String language) {
        String l = language.equals("iw") ? "he" : language;
        for (Alphabet a : OTHERS) if (a.language.equals(l)) return a;
        return null;
    }

    boolean hasVowels() { return !vowels.isEmpty(); }

    /** Only alphabets with capital letters can be shown in small ones. */
    boolean hasSmall() { return !letters.toLowerCase(Locale.ROOT).equals(letters); }

    String small(String letter) { return letter.toLowerCase(Locale.forLanguageTag(language)); }

    List<String> pool(int kind) {
        List<String> pool = new ArrayList<>();
        for (char c : letters.toCharArray()) {
            boolean vowel = vowels.indexOf(c) >= 0;
            if (kind == ALL || !hasVowels() || (kind == VOWELS ? vowel : !vowel && neither.indexOf(c) < 0)) pool.add(String.valueOf(c));
        }
        return pool;
    }

    /** "A–Z (26)": the number tells the Spanish or Turkish alphabet from the English one. */
    String name() { return letters.charAt(0) + "\u2013" + letters.charAt(letters.length() - 1) + " (" + letters.length() + ")"; }
}
