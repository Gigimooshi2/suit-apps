package com.suit.timezoneconverter;

import android.icu.text.TimeZoneNames;
import android.icu.util.TimeZone;
import android.icu.util.ULocale;

import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** The places to pick from. City, country and zone names come from Android itself, in the app's language. */
final class Zones {

    static final class Zone {
        final String id;
        final String city;
        final String country;
        private final String haystack;

        Zone(String id, String city, String country, String haystack) {
            this.id = id;
            this.city = city;
            this.country = country;
            this.haystack = haystack;
        }

        java.util.TimeZone zone() { return java.util.TimeZone.getTimeZone(id); }
    }

    private static final String UTC = "UTC";
    /** Shown first while nothing is typed. */
    private static final String[] POPULAR = {
            "America/New_York", "America/Chicago", "America/Denver", "America/Los_Angeles", "Europe/London",
            "Europe/Paris", "Europe/Berlin", "Asia/Dubai", "Asia/Kolkata", "Asia/Manila", "Asia/Shanghai",
            "Asia/Tokyo", "Australia/Sydney"};
    /** Abbreviations people type. Android only knows the ones used in the phone's own country. */
    private static final String[][] SHORT = {
            {"America/New_York", "est edt et eastern boston miami washington atlanta"},
            {"America/Chicago", "cst cdt ct central dallas houston"},
            {"America/Denver", "mst mdt mt mountain"},
            {"America/Phoenix", "mst arizona"},
            {"America/Los_Angeles", "pst pdt pt pacific san francisco seattle california"},
            {"America/Anchorage", "akst akdt alaska"},
            {"Pacific/Honolulu", "hst hawaii"},
            {"America/Halifax", "ast adt atlantic"},
            {"America/St_Johns", "nst ndt"},
            {"America/Sao_Paulo", "brt"},
            {"Europe/London", "gmt bst uk england"},
            {"Europe/Lisbon", "wet west"},
            {"Europe/Paris", "cet cest"}, {"Europe/Berlin", "cet cest"}, {"Europe/Madrid", "cet cest"},
            {"Europe/Rome", "cet cest"}, {"Europe/Amsterdam", "cet cest"}, {"Europe/Warsaw", "cet cest"},
            {"Europe/Athens", "eet eest"}, {"Europe/Bucharest", "eet eest"}, {"Europe/Kiev", "eet eest kyiv"},
            {"Europe/Moscow", "msk"},
            {"Europe/Istanbul", "trt"},
            {"Asia/Jerusalem", "ist idt tel aviv"},
            {"Asia/Dubai", "gst uae abu dhabi"},
            {"Asia/Karachi", "pkt"},
            {"Asia/Kolkata", "ist mumbai delhi bangalore calcutta kolkata"},
            {"Asia/Dhaka", "bst"},
            {"Asia/Bangkok", "ict"}, {"Asia/Ho_Chi_Minh", "ict saigon hanoi"},
            {"Asia/Jakarta", "wib"},
            {"Asia/Shanghai", "cst beijing"},
            {"Asia/Hong_Kong", "hkt"},
            {"Asia/Singapore", "sgt"},
            {"Asia/Manila", "pht pst"},
            {"Asia/Tokyo", "jst"}, {"Asia/Seoul", "kst"},
            {"Australia/Perth", "awst"}, {"Australia/Darwin", "acst"}, {"Australia/Adelaide", "acst acdt"},
            {"Australia/Brisbane", "aest"}, {"Australia/Sydney", "aest aedt canberra"}, {"Australia/Melbourne", "aest aedt"},
            {"Pacific/Auckland", "nzst nzdt"},
            {"Africa/Lagos", "wat"}, {"Africa/Johannesburg", "sast"}, {"Africa/Nairobi", "eat"}, {"Africa/Cairo", "eet eest"}};

    private static List<Zone> cache;
    private static Locale cacheLocale;

    private Zones() { }

    /** Every place, the popular ones first and then by city name. Slow the first time, so call it off the main thread early. */
    static synchronized List<Zone> all(Locale locale) {
        if (cache != null && locale.equals(cacheLocale)) return cache;
        Map<String, String> shortNames = new HashMap<>();
        for (String[] s : SHORT) shortNames.put(canonical(s[0]), s[1]);
        TimeZoneNames names = TimeZoneNames.getInstance(ULocale.forLocale(locale));
        TimeZoneNames english = TimeZoneNames.getInstance(ULocale.US);
        long now = System.currentTimeMillis();
        Set<String> ids = new HashSet<>(TimeZone.getAvailableIDs(TimeZone.SystemTimeZoneType.CANONICAL_LOCATION, null, null));
        Map<String, Zone> byId = new HashMap<>();
        for (String id : ids) {
            Zone z = build(id, locale, names, english, shortNames.get(id), now);
            if (z != null) byId.put(id, z);
        }
        List<Zone> rest = new ArrayList<>(byId.values());
        Collator collator = Collator.getInstance(locale);
        Collections.sort(rest, (a, b) -> collator.compare(a.city, b.city));
        List<Zone> out = new ArrayList<>();
        out.add(utc());
        for (String id : POPULAR) {
            Zone z = byId.get(canonical(id));
            if (z != null && !out.contains(z)) out.add(z);
        }
        for (Zone z : rest) if (!out.contains(z)) out.add(z);
        cache = Collections.unmodifiableList(out);
        cacheLocale = locale;
        return cache;
    }

    /** One place without building the whole list. An older name of a zone works too; an unknown one gives UTC. */
    static Zone one(Locale locale, String id) {
        Zone z = null;
        if (!UTC.equals(id)) {
            z = build(canonical(id), locale, TimeZoneNames.getInstance(ULocale.forLocale(locale)),
                    TimeZoneNames.getInstance(ULocale.US), null, System.currentTimeMillis());
        }
        return z == null ? utc() : z;
    }

    private static Zone utc() { return new Zone(UTC, UTC, "GMT", "utc gmt zulu coordinated universal time"); }

    private static Zone build(String id, Locale locale, TimeZoneNames names, TimeZoneNames english, String shortNames, long now) {
        String region;
        try {
            region = TimeZone.getRegion(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (region == null || region.equals("001")) return null;  // Etc/GMT+3 and the like belong to no country
        Locale place = new Locale("", region);
        String plain = id.substring(id.lastIndexOf('/') + 1).replace('_', ' ');
        String city = names.getExemplarLocationName(id);
        if (city == null || city.isEmpty()) city = plain;
        String country = place.getDisplayCountry(locale);
        StringBuilder hay = new StringBuilder();
        hay.append(city).append(' ').append(plain).append(' ').append(country).append(' ')
                .append(place.getDisplayCountry(Locale.US)).append(' ');
        String englishCity = english.getExemplarLocationName(id);
        if (englishCity != null) hay.append(englishCity).append(' ');
        String meta = names.getMetaZoneID(id, now);
        if (meta != null) {
            for (TimeZoneNames.NameType type : new TimeZoneNames.NameType[]{TimeZoneNames.NameType.LONG_GENERIC, TimeZoneNames.NameType.LONG_STANDARD}) {
                String a = names.getMetaZoneDisplayName(meta, type);
                String b = english.getMetaZoneDisplayName(meta, type);
                if (a != null) hay.append(a).append(' ');
                if (b != null) hay.append(b).append(' ');
            }
        }
        if (shortNames != null) hay.append(shortNames);
        return new Zone(id, city, country, simplify(hay.toString()));
    }

    /** Places where every typed word starts a word of the city, country or zone name. */
    static List<Zone> search(List<Zone> all, String typed) {
        String q = simplify(typed).trim();
        if (q.isEmpty()) return all;
        String[] words = q.split(" +");
        List<Zone> out = new ArrayList<>();
        for (Zone z : all) {
            String hay = " " + z.haystack;
            boolean ok = true;
            for (String word : words) if (!hay.contains(" " + word)) { ok = false; break; }
            if (ok) out.add(z);
        }
        return out;
    }

    /** Lower case, no accents, only spaces between words. */
    static String simplify(String s) {
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{Mn}+", "");
        return t.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ");
    }

    private static String canonical(String id) {
        String c = TimeZone.getCanonicalID(id);
        return c == null ? id : c;
    }
}
