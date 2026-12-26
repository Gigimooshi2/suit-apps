package com.suit.microphonetest;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import java.text.NumberFormat;

/** One button: say something, see that the microphone hears it, and play it back. */
public class MainActivity extends BaseActivity {

    private static final int REQUEST = 1;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable playEnd = this::stopPlaying;
    private TextView status, loudest, device, note;
    private LevelView picture;
    private Button start, play;
    private Recorder recorder;
    private Levels levels;
    private short[] sound;
    private int length;
    private AudioTrack track;
    /** Android no longer shows its question, so the button leads to the phone's settings. */
    private boolean blocked;
    private int plain;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setup(R.layout.main_activity);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        status = findViewById(R.id.status);
        loudest = findViewById(R.id.loudest);
        device = findViewById(R.id.device);
        note = findViewById(R.id.note);
        picture = findViewById(R.id.levels);
        start = findViewById(R.id.start);
        play = findViewById(R.id.play);
        start.setOnClickListener(v -> { if (recorder != null) recorder.finish(); else begin(); });
        play.setOnClickListener(v -> { if (track != null) stopPlaying(); else playBack(); });
        plain = status.getCurrentTextColor();
        say(R.string.ready, false);
        showLoudest(Levels.NOTHING);
        play.setEnabled(false);
        String demo = getIntent().getStringExtra("demo");
        if (demo != null) demo(demo);
    }

    @Override
    protected void onPause() {
        if (recorder != null) recorder.finish();
        stopPlaying();
        super.onPause();
    }

    /** Turning the phone does not restart the app, so a running test goes on; only the heights change. */
    @Override
    public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        status.setMinHeight(getResources().getDimensionPixelSize(R.dimen.status_height));
        ViewGroup.LayoutParams size = picture.getLayoutParams();
        size.height = getResources().getDimensionPixelSize(R.dimen.level_height);
        picture.setLayoutParams(size);
    }

    private boolean allowed() {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    // ------------------------------------------------------------------ the test

    private void begin() {
        if (!allowed()) {
            if (blocked) openSettings();
            else requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST);
            return;
        }
        blocked = false;
        stopPlaying();
        Levels now = new Levels();
        levels = now;
        length = 0;
        picture.clear();
        showLoudest(Levels.NOTHING);
        device.setText("");
        note.setText(R.string.private_note);
        say(R.string.listening, false);
        start.setText(R.string.stop);
        play.setEnabled(false);
        picture.setKeepScreenOn(true);
        recorder = new Recorder(new Recorder.Listener() {
            @Override public void onPiece(double db, int type) { main.post(() -> piece(now, db, type)); }
            @Override public void onDone(short[] all, int n) { main.post(() -> done(all, n)); }
        });
        recorder.start();
    }

    private void piece(Levels now, double db, int type) {
        if (now != levels || recorder == null) return;
        now.add(db);
        picture.add(Levels.share(db));
        showLoudest(now.loudest());
        showDevice(type);
        showVerdict(now.verdict(false));
    }

    private void done(short[] all, int n) {
        recorder = null;
        if (isDestroyed()) return;
        picture.setKeepScreenOn(false);
        start.setText(R.string.start);
        sound = all;
        length = n;
        if (n == 0) { say(R.string.busy, false); return; }
        Levels.Verdict verdict = levels.verdict(true);
        showVerdict(verdict);
        play.setEnabled(verdict != Levels.Verdict.SILENT);
    }

    private void say(int text, boolean good) {
        String s = (good ? "\u2713 " : "") + getString(text);
        if (s.contentEquals(status.getText())) return;  // a screen reader reads every change aloud
        status.setText(s);
        status.setTextSize(s.length() > 60 ? 19 : 24);
        status.setTextColor(good ? getColor(R.color.good) : plain);
    }

    private void showVerdict(Levels.Verdict v) {
        int text = v == Levels.Verdict.WORKS ? R.string.works : v == Levels.Verdict.QUIET ? R.string.quiet
                : v == Levels.Verdict.SILENT ? R.string.silent : R.string.listening;
        say(text, v == Levels.Verdict.WORKS);
    }

    private void showLoudest(double db) {
        String percent = NumberFormat.getPercentInstance(getResources().getConfiguration().getLocales().get(0)).format(Levels.share(db));
        loudest.setText(getString(R.string.loudest, percent));
    }

    private void showDevice(int type) {
        int text;
        switch (type) {
            case AudioDeviceInfo.TYPE_BUILTIN_MIC: text = R.string.mic_phone; break;
            case AudioDeviceInfo.TYPE_WIRED_HEADSET:
            case AudioDeviceInfo.TYPE_USB_DEVICE:
            case AudioDeviceInfo.TYPE_USB_ACCESSORY:
            case 22:  /* TYPE_USB_HEADSET, Android 8 */ text = R.string.mic_wired; break;
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
            case 26:  /* TYPE_BLE_HEADSET, Android 12 */ text = R.string.mic_bluetooth; break;
            default: return;
        }
        device.setText(text);
    }

    // ------------------------------------------------------------------ playing it back

    private void playBack() {
        if (sound == null || length == 0) return;
        try {
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(Recorder.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(length * 2)
                    .build();
            track.write(sound, 0, length);
            track.play();
        } catch (IllegalStateException | IllegalArgumentException | UnsupportedOperationException e) {
            stopPlaying();
            return;
        }
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        note.setText(audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 ? R.string.volume : R.string.private_note);
        play.setText(R.string.stop);
        main.postDelayed(playEnd, length * 1000L / Recorder.RATE + 300);
    }

    private void stopPlaying() {
        main.removeCallbacks(playEnd);
        if (track != null) { track.release(); track = null; }
        play.setText(R.string.play);
    }

    // ------------------------------------------------------------------ permission

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code != REQUEST || results.length == 0) return;
        if (allowed()) { begin(); return; }
        blocked = !shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO);
        say(blocked ? R.string.settings : R.string.permission, false);
    }

    private void openSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null)));
        } catch (ActivityNotFoundException ignored) { }
    }

    // ------------------------------------------------------------------ store pictures

    /** Fixed pictures without a microphone: "listening", "works" or "silent". */
    private void demo(String what) {
        int bars = what.equals("silent") ? 0 : what.equals("listening") ? 24 : 50;
        double top = Levels.NOTHING;
        for (int i = 0; i < bars; i++) {
            double word = Math.abs(Math.sin(i * 0.42)) * (0.55 + 0.45 * Math.sin(i * 1.7 + 1));
            double db = -56 + 44 * Math.max(0.04, word);
            top = Math.max(top, db);
            picture.add(Levels.share(db));
        }
        showLoudest(top);
        showDevice(AudioDeviceInfo.TYPE_BUILTIN_MIC);
        showVerdict(what.equals("works") ? Levels.Verdict.WORKS : what.equals("silent") ? Levels.Verdict.SILENT : Levels.Verdict.LISTENING);
        if (what.equals("listening")) start.setText(R.string.stop);
        play.setEnabled(what.equals("works"));
    }
}
