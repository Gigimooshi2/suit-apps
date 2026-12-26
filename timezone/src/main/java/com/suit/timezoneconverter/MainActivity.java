package com.suit.timezoneconverter;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.BidiFormatter;
import android.text.Editable;
import android.text.TextDirectionHeuristics;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Pick a time in one place and see what time it is in another. */
public class MainActivity extends BaseActivity {

    private static final String KEY_FROM = "from";
    private static final String KEY_TO = "to";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final TextView[][] chart = new TextView[24][2];
    private Locale locale;
    private SharedPreferences prefs;
    private Zones.Zone from;
    private Zones.Zone to;
    /** The date and time on the clocks of the first place: year, month (0 to 11), day, hour, minute. */
    private int[] when;
    /** True while the screen follows the current time. */
    private boolean live = true;
    private boolean demo;
    private TextView fromPlace, fromInfo, toPlace, toInfo, result, resultDate, diff;
    private Button timeB, dateB;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (live) { setNow(); show(); }
            handler.postDelayed(this, 60_000 - System.currentTimeMillis() % 60_000 + 50);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setup(R.layout.main_activity);
        locale = getResources().getConfiguration().getLocales().get(0);
        prefs = getSharedPreferences("zones", MODE_PRIVATE);
        fromPlace = findViewById(R.id.fromPlace);
        fromInfo = findViewById(R.id.fromInfo);
        toPlace = findViewById(R.id.toPlace);
        toInfo = findViewById(R.id.toInfo);
        result = findViewById(R.id.result);
        resultDate = findViewById(R.id.resultDate);
        diff = findViewById(R.id.diff);
        timeB = findViewById(R.id.time);
        dateB = findViewById(R.id.date);

        new Thread(() -> Zones.all(locale)).start();  // ready by the time a list is opened
        String phone = TimeZone.getDefault().getID();
        String demoZones = getIntent().getStringExtra("demo");
        demo = demoZones != null;
        if (demo) {
            // Fixed places and time for store pictures: "Asia/Tokyo,America/New_York".
            String[] z = demoZones.split(",");
            from = Zones.one(locale, z[0]);
            to = Zones.one(locale, z[1]);
            when = new int[]{2027, 0, 14, 15, 0};
            live = false;
        } else {
            from = Zones.one(locale, prefs.getString(KEY_FROM, phone));
            String other = from.id.equals("America/New_York") ? "Europe/London" : "America/New_York";
            to = Zones.one(locale, prefs.getString(KEY_TO, other));
            setNow();
            if (state != null && !state.getBoolean("live", true) && state.getIntArray("when") != null) {
                live = false;
                when = state.getIntArray("when");
            }
        }

        fromPlace.setOnClickListener(v -> pick(true));
        toPlace.setOnClickListener(v -> pick(false));
        timeB.setOnClickListener(v -> new TimePickerDialog(this, (p, h, m) -> {
            live = false; when[3] = h; when[4] = m; show();
        }, when[3], when[4], DateFormat.is24HourFormat(this)).show());
        dateB.setOnClickListener(v -> new DatePickerDialog(this, (p, y, m, day) -> {
            live = false; when[0] = y; when[1] = m; when[2] = day; show();
        }, when[0], when[1], when[2]).show());
        findViewById(R.id.now).setOnClickListener(v -> { live = true; setNow(); show(); });
        findViewById(R.id.swap).setOnClickListener(v -> {
            long moment = moment();
            Zones.Zone z = from; from = to; to = z;
            when = Convert.fields(from.zone(), moment);
            save(); show();
        });
        findViewById(R.id.copy).setOnClickListener(v -> copy());
        buildChart();
        show();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("live", live);
        out.putIntArray("when", when);
    }

    @Override protected void onResume() { super.onResume(); handler.post(tick); }
    @Override protected void onPause() { handler.removeCallbacks(tick); super.onPause(); }

    private void setNow() { when = Convert.fields(from.zone(), System.currentTimeMillis()); }

    private long moment() { return Convert.millis(from.zone(), when[0], when[1], when[2], when[3], when[4]); }

    private void save() {
        if (!demo) prefs.edit().putString(KEY_FROM, from.id).putString(KEY_TO, to.id).apply();
    }

    private String time(TimeZone zone, long millis) {
        return format(DateFormat.is24HourFormat(this) ? "Hm" : "hma", zone, millis);
    }

    private String date(TimeZone zone, long millis) { return format("EEEyMMMd", zone, millis); }

    private String format(String skeleton, TimeZone zone, long millis) {
        SimpleDateFormat f = new SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, skeleton), locale);
        f.setTimeZone(zone);
        return f.format(new Date(millis));
    }

    /** Keeps "GMT-5" and "+14:00" in one piece inside right-to-left text. */
    private String ltr(String s) {
        return BidiFormatter.getInstance(locale).unicodeWrap(s, TextDirectionHeuristics.LTR);
    }

    private void show() {
        TimeZone a = from.zone(), b = to.zone();
        long t = moment();
        fromPlace.setText(from.city + "  ▾");
        toPlace.setText(to.city + "  ▾");
        fromInfo.setText(info(from, t));
        toInfo.setText(info(to, t));
        // The picked wall-clock time, or what it becomes when the clocks jump over it in spring.
        timeB.setText(time(a, t));
        dateB.setText(date(a, t));
        result.setText(time(b, t));
        resultDate.setText(date(b, t));
        diff.setText(getString(R.string.diff, ltr(Convert.hours(Convert.aheadMinutes(a, b, t)))));
        int accent = getColor(R.color.colorPrimary);
        int[] shown = Convert.fields(a, t);
        for (int h = 0; h < 24; h++) {
            long row = Convert.millis(a, when[0], when[1], when[2], h, 0);
            boolean here = h == shown[3];
            chart[h][0].setText(time(a, row));
            String other = time(b, row);
            if (Convert.dayShift(a, b, row) != 0) other += "  " + format("EEE", b, row);
            chart[h][1].setText(other);
            for (TextView cell : chart[h]) {
                cell.setTypeface(null, here ? Typeface.BOLD : Typeface.NORMAL);
                if (here) cell.setTextColor(accent); else cell.setTextColor(result.getTextColors());
            }
        }
        ((TextView) findViewById(R.id.chartFrom)).setText(from.city);
        ((TextView) findViewById(R.id.chartTo)).setText(to.city);
    }

    private String info(Zones.Zone z, long t) {
        String gmt = ltr(Convert.gmt(z.zone(), t));
        return z.country.isEmpty() || z.country.equals("GMT") ? gmt : z.country + " \u00B7 " + gmt;
    }

    private void buildChart() {
        LinearLayout box = findViewById(R.id.chart);
        for (int h = -1; h < 24; h++) {
            LinearLayout row = new LinearLayout(this);
            for (int side = 0; side < 2; side++) {
                TextView cell = new TextView(this);
                cell.setTextSize(h < 0 ? 15 : 17);
                cell.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
                int pad = Math.round(5 * getResources().getDisplayMetrics().density);
                cell.setPaddingRelative(pad, pad, pad, pad);
                if (h < 0) {
                    cell.setId(side == 0 ? R.id.chartFrom : R.id.chartTo);
                    cell.setTypeface(null, Typeface.BOLD);
                } else {
                    chart[h][side] = cell;
                }
                row.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            }
            box.addView(row);
        }
    }

    private void copy() {
        long t = moment();
        String text = from.city + ": " + time(from.zone(), t) + ", " + date(from.zone(), t) + "\n"
                + to.city + ": " + time(to.zone(), t) + ", " + date(to.zone(), t);
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), text));
        // Android 13 and newer shows its own message when something is copied.
        if (android.os.Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show();
    }

    private void pick(boolean first) {
        View box = LayoutInflater.from(this).inflate(R.layout.picker, null);
        EditText search = box.findViewById(R.id.search);
        ListView list = box.findViewById(R.id.list);
        View none = box.findViewById(R.id.none);
        List<Zones.Zone> all = Zones.all(locale);
        ZoneAdapter adapter = new ZoneAdapter(all);
        list.setAdapter(adapter);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(first ? R.string.from : R.string.to)
                .setView(box)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                adapter.show(Zones.search(all, s.toString()));
                none.setVisibility(adapter.getCount() == 0 ? View.VISIBLE : View.GONE);
                list.setSelection(0);
            }
        });
        list.setOnItemClickListener((parent, view, position, id) -> {
            Zones.Zone z = adapter.getItem(position);
            if (first) from = z; else to = z;
            if (live) setNow();
            save();
            show();
            dialog.dismiss();
        });
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    private final class ZoneAdapter extends BaseAdapter {
        private List<Zones.Zone> items;
        private final long now = demo ? moment() : System.currentTimeMillis();

        ZoneAdapter(List<Zones.Zone> items) { this.items = items; }

        void show(List<Zones.Zone> found) { items = found; notifyDataSetChanged(); }

        @Override public int getCount() { return items.size(); }
        @Override public Zones.Zone getItem(int i) { return items.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View old, ViewGroup parent) {
            View v = old != null ? old : getLayoutInflater().inflate(R.layout.picker_row, parent, false);
            Zones.Zone z = items.get(i);
            ((TextView) v.findViewById(R.id.rowCity)).setText(z.city);
            ((TextView) v.findViewById(R.id.rowInfo)).setText(info(z, now));
            ((TextView) v.findViewById(R.id.rowTime)).setText(time(z.zone(), now));
            return v;
        }
    }
}
