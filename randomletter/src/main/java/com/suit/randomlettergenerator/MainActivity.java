package com.suit.randomlettergenerator;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** One button: a new random letter, or several. */
public class MainActivity extends BaseActivity {

    private static final int MOST = 10, KEPT = 30;

    private final Draw draw = new Draw(new SecureRandom());
    private SharedPreferences prefs;
    private TextView letters, before, count;
    private Button alphabetButton;
    private CompoundButton small, noRepeats;
    private Alphabet alphabet, own;
    private int howMany, kind;
    private List<String> now = new ArrayList<>(), earlier = new ArrayList<>();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setup(R.layout.main_activity);
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        letters = findViewById(R.id.letters);
        before = findViewById(R.id.before);
        count = findViewById(R.id.count);
        alphabetButton = findViewById(R.id.alphabet);
        small = findViewById(R.id.small);
        noRepeats = findViewById(R.id.no_repeats);
        RadioGroup kinds = findViewById(R.id.kind);

        own = Alphabet.of(getResources().getConfiguration().getLocales().get(0).getLanguage());
        alphabet = own != null && prefs.getBoolean("own", true) ? own : Alphabet.ENGLISH;
        howMany = Math.max(1, Math.min(MOST, prefs.getInt("count", 1)));
        kind = prefs.getInt("kind", Alphabet.ALL);
        small.setChecked(prefs.getBoolean("small", false));
        noRepeats.setChecked(prefs.getBoolean("noRepeats", false));
        small.setSaveEnabled(false);
        noRepeats.setSaveEnabled(false);
        kinds.check(kind == Alphabet.VOWELS ? R.id.vowels : kind == Alphabet.CONSONANTS ? R.id.consonants : R.id.all);
        if (state != null) {
            now = new ArrayList<>(state.getStringArrayList("now"));
            earlier = new ArrayList<>(state.getStringArrayList("earlier"));
            draw.used.append(state.getString("used", ""));
        }

        findViewById(R.id.next).setOnClickListener(this::next);
        findViewById(R.id.card).setOnClickListener(this::next);
        findViewById(R.id.fewer).setOnClickListener(v -> howMany(-1));
        findViewById(R.id.more).setOnClickListener(v -> howMany(1));
        kinds.setOnCheckedChangeListener((g, id) -> {
            kind = id == R.id.vowels ? Alphabet.VOWELS : id == R.id.consonants ? Alphabet.CONSONANTS : Alphabet.ALL;
            draw.startAgain();
            show();
        });
        small.setOnCheckedChangeListener((b, on) -> show());
        noRepeats.setOnCheckedChangeListener((b, on) -> { draw.startAgain(); show(); });
        alphabetButton.setOnClickListener(v -> {
            alphabet = alphabet == own ? Alphabet.ENGLISH : own;
            draw.startAgain();
            next(v);
        });
        findViewById(R.id.copy).setOnClickListener(v -> copy());

        String demo = getIntent().getStringExtra("demo");  // fixed letters for the store pictures
        if (demo != null && state == null) {
            now = new ArrayList<>(Arrays.asList(demo.split(",")));
            earlier = new ArrayList<>(Arrays.asList("K", "B", "W", "F", "O", "T", "M"));
            howMany = now.size();
        }
        if (now.isEmpty()) now = draw.next(pool(), howMany, noRepeats.isChecked());
        show();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putStringArrayList("now", new ArrayList<>(now));
        out.putStringArrayList("earlier", new ArrayList<>(earlier));
        out.putString("used", draw.used.toString());
    }

    @Override
    protected void onPause() {
        SharedPreferences.Editor e = prefs.edit().putInt("count", howMany).putInt("kind", kind)
                .putBoolean("small", small.isChecked()).putBoolean("noRepeats", noRepeats.isChecked());
        if (own != null) e.putBoolean("own", alphabet == own);
        e.apply();
        super.onPause();
    }

    private List<String> pool() { return alphabet.pool(kind); }

    private void next(View v) {
        v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        List<String> last = new ArrayList<>(now);
        last.addAll(earlier);
        earlier = new ArrayList<>(last.subList(0, Math.min(KEPT, last.size())));
        now = draw.next(pool(), howMany, noRepeats.isChecked());
        show();
    }

    private void howMany(int change) {
        howMany = Math.max(1, Math.min(MOST, howMany + change));
        show();
    }

    private String written(List<String> list) {
        StringBuilder s = new StringBuilder();
        for (String l : list) s.append(s.length() == 0 ? "" : " ").append(small.isChecked() ? alphabet.small(l) : l);
        return s.toString();
    }

    private void show() {
        letters.setText(written(now));
        before.setText(earlier.isEmpty() ? "" : getString(R.string.before, written(earlier)));
        count.setText(String.valueOf(howMany));
        findViewById(R.id.fewer).setEnabled(howMany > 1);
        findViewById(R.id.more).setEnabled(howMany < MOST);
        findViewById(R.id.kind).setVisibility(alphabet.hasVowels() ? View.VISIBLE : View.GONE);
        small.setVisibility(alphabet.hasSmall() ? View.VISIBLE : View.GONE);
        noRepeats.setText(noRepeats.isChecked() ? getString(R.string.left, draw.leftCount(pool())) : getString(R.string.no_repeats));
        alphabetButton.setVisibility(own != null ? View.VISIBLE : View.GONE);
        alphabetButton.setText(getString(R.string.alphabet, alphabet.name()));
    }

    private void copy() {
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), written(now)));
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show();  // newer phones show their own
    }
}
