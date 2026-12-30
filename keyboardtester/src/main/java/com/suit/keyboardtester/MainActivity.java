package com.suit.keyboardtester;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.hardware.input.InputManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.InputDevice;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;

/** Press a key on the connected keyboard and it lights up. */
public class MainActivity extends BaseActivity implements InputManager.InputDeviceListener {

    private static final String NO_KEYBOARD = "none";

    private final Board board = new Board();
    private KeyboardView view;
    private TextView device, last, codes, count, other;
    private InputManager input;
    private String lastName = "", demo;
    private int lastCode, lastScan;
    private boolean connected, phoneKeyboardOpen;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setup(R.layout.main_activity);
        input = (InputManager) getSystemService(Context.INPUT_SERVICE);
        view = findViewById(R.id.board);
        device = findViewById(R.id.device);
        last = findViewById(R.id.last);
        codes = findViewById(R.id.codes);
        count = findViewById(R.id.count);
        other = findViewById(R.id.other);
        demo = getIntent().getStringExtra("demo");  // for the store pictures
        if (state != null) restore(state);
        else if (demo != null) demo();
        view.setBoard(board);
        findViewById(R.id.reset).setOnClickListener(v -> {
            board.startAgain();
            lastName = "";
            show();
        });
        findViewById(R.id.bluetooth).setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
            } catch (ActivityNotFoundException | SecurityException e) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
        });
        findViewById(R.id.phone_keyboard).setOnClickListener(v -> {
            view.setTyping(true);
            view.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.restartInput(view);
            imm.showSoftInput(view, 0);
        });
        // asked after every layout: the insets themselves are used up before they reach the picture
        view.getViewTreeObserver().addOnGlobalLayoutListener(this::checkPhoneKeyboard);
        findKeyboard();
        show();
        view.requestFocus();  // no button looks chosen while keys are tested
    }

    // ---- which keyboard is connected

    @Override protected void onStart() { super.onStart(); input.registerInputDeviceListener(this, null); findKeyboard(); }
    @Override protected void onStop() { input.unregisterInputDeviceListener(this); super.onStop(); }
    @Override public void onInputDeviceAdded(int id) { findKeyboard(); }
    @Override public void onInputDeviceRemoved(int id) { board.letGo(); findKeyboard(); view.invalidate(); }
    @Override public void onInputDeviceChanged(int id) { findKeyboard(); }

    private boolean isKeyboard(InputDevice d) {
        if (d == null || d.isVirtual() || d.getKeyboardType() != InputDevice.KEYBOARD_TYPE_ALPHABETIC) return false;
        // some phones list a built-in part as a keyboard, although they have none
        return Build.VERSION.SDK_INT < 29 || d.isExternal() || getResources().getConfiguration().keyboard == Configuration.KEYBOARD_QWERTY;
    }

    private void findKeyboard() {
        InputDevice found = null;
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (isKeyboard(d) && (found == null || Build.VERSION.SDK_INT >= 29 && d.isExternal())) found = d;
        }
        connected = demo != null ? !demo.equals(NO_KEYBOARD) : found != null;
        device.setText(!connected ? getString(R.string.connect) : demo != null ? "Bluetooth Keyboard" : found.getName());
        if (connected) view.setTyping(false);
        if (connected && demo == null) readLayout(found);
        showHints();
    }

    private void checkPhoneKeyboard() {
        WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(view);
        boolean open = insets != null && insets.isVisible(WindowInsetsCompat.Type.ime());
        if (open == phoneKeyboardOpen) return;
        phoneKeyboardOpen = open;
        view.setMainOnly(open);
        adView.setVisibility(open ? View.GONE : View.VISIBLE);  // no ad next to keys that are being tapped
        showHints();
    }

    /** With the phone's keyboard open there is only room for the key and the picture. */
    private void showHints() {
        boolean upright = getResources().getConfiguration().orientation != Configuration.ORIENTATION_LANDSCAPE;
        device.setVisibility(phoneKeyboardOpen ? View.GONE : View.VISIBLE);
        findViewById(R.id.connect).setVisibility(connected || phoneKeyboardOpen ? View.GONE : View.VISIBLE);
        findViewById(R.id.note).setVisibility(phoneKeyboardOpen || !upright ? View.GONE : View.VISIBLE);
    }

    /** Puts the letters of the keyboard's own layout on the keys, for example Z and Y swapped on a German one. */
    private void readLayout(InputDevice d) {
        KeyCharacterMap map = d.getKeyCharacterMap();
        for (Board.Key k : board.keys) {
            if (!k.printed() || k.scan == Board.ISO_SCAN) continue;
            int code = Build.VERSION.SDK_INT >= 33 ? d.getKeyCodeForKeyLocation(k.code) : k.code;
            char c = code == KeyEvent.KEYCODE_UNKNOWN ? 0 : map.getDisplayLabel(code);
            k.label = c > ' ' ? String.valueOf(c) : k.name;
        }
        view.invalidate();
    }

    // ---- keys

    /** Volume and back buttons of the phone itself keep working; everything else belongs to the test. */
    private boolean isForTest(KeyEvent e) {
        InputDevice d = e.getDevice();
        boolean outside = d != null && !d.isVirtual() && (isKeyboard(d) || Build.VERSION.SDK_INT >= 29 && d.isExternal());
        return outside || !e.isSystem();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (!isForTest(e)) return super.dispatchKeyEvent(e);
        int code = e.getKeyCode(), scan = e.getScanCode();
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
            String name = Board.nameOf(KeyEvent.keyCodeToString(code), code, scan);
            int i = board.down(e.getDeviceId(), scan, code, name);
            if (i >= 0) {
                Board.Key k = board.keys.get(i);
                if (k.printed() && scan != 0 && e.getDisplayLabel() > ' ') k.label = String.valueOf(e.getDisplayLabel());
                name = k.printed() ? k.label : k.name;
            }
            lastName = name;
            lastCode = code;
            lastScan = scan;
            show();
        } else if (e.getAction() == KeyEvent.ACTION_UP) {
            board.up(e.getDeviceId(), scan, code);
            view.invalidate();
        }
        return !stillWorks(code) || super.dispatchKeyEvent(e);
    }

    /** A volume or play key is counted and still does its job. */
    private static boolean stillWorks(int code) {
        switch (code) {
            case KeyEvent.KEYCODE_VOLUME_UP: case KeyEvent.KEYCODE_VOLUME_DOWN: case KeyEvent.KEYCODE_VOLUME_MUTE:
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE: case KeyEvent.KEYCODE_MEDIA_PLAY: case KeyEvent.KEYCODE_MEDIA_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_STOP: case KeyEvent.KEYCODE_MEDIA_NEXT: case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                return true;
            default:
                return false;
        }
    }

    /** Keys let go while another window is in front are never reported. */
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus) board.letGo();
        view.invalidate();
    }

    private void show() {
        last.setText(lastName.isEmpty() ? getString(R.string.press) : lastName);
        codes.setVisibility(lastName.isEmpty() ? View.GONE : View.VISIBLE);
        codes.setText(lastName.isEmpty() ? "" : lastScan == 0 ? getString(R.string.code, lastCode) : getString(R.string.codes, lastCode, lastScan));
        count.setText(getString(R.string.tested, board.count()) + "\n" + getString(R.string.at_once, board.most));
        other.setVisibility(board.other.isEmpty() ? View.GONE : View.VISIBLE);
        other.setText(getString(R.string.other, android.text.TextUtils.join(", ", board.other)));
        view.setContentDescription(getString(R.string.tested, board.count()));
        view.invalidate();
    }

    // ---- turning the phone

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putIntegerArrayList("tested", new ArrayList<>(board.tested));
        out.putStringArrayList("other", new ArrayList<>(board.other));
        out.putInt("most", board.most);
        out.putBoolean("iso", board.iso);
        out.putString("last", lastName);
        out.putInt("code", lastCode);
        out.putInt("scan", lastScan);
    }

    private void restore(Bundle state) {
        board.tested.addAll(state.getIntegerArrayList("tested"));
        board.other.addAll(state.getStringArrayList("other"));
        board.most = state.getInt("most");
        if (state.getBoolean("iso")) board.showIso();
        lastName = state.getString("last", "");
        lastCode = state.getInt("code");
        lastScan = state.getInt("scan");
    }

    /** "Q,W,E;A,S": Q, W and E tested, A and S held down. "!L;F": all but L tested, F held down. */
    private void demo() {
        if (demo.equals(NO_KEYBOARD)) return;
        String[] parts = demo.split(";");
        if (parts[0].startsWith("!")) {
            for (int i = 0; i < board.keys.size(); i++) {
                Board.Key k = board.keys.get(i);
                if (!k.kept() && k.scan != Board.ISO_SCAN && !("," + parts[0].substring(1) + ",").contains("," + k.name + ",")) board.mark(i);
            }
        } else for (String s : parts[0].split(",")) board.mark(board.find(s));
        for (String s : parts[1].split(",")) {
            Board.Key k = board.keys.get(board.find(s));
            board.down(1, k.scan, k.code, "");
            lastName = k.name;
            lastCode = k.code;
            lastScan = k.scan;
        }
    }
}
