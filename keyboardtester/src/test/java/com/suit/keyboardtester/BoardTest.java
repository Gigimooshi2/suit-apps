package com.suit.keyboardtester;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class BoardTest {

    private final Board b = new Board();

    private String at(int scan, int code) { int i = b.find(scan, code); return i < 0 ? null : b.keys.get(i).name; }

    @Test public void aFullKeyboardAndTheEuropeanKey() {
        assertEquals(105, b.keys.size());
        Set<Integer> scans = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (Board.Key k : b.keys) {
            assertTrue(k.name, scans.add(k.scan));
            assertTrue(k.name, names.add(k.name));
        }
    }

    @Test public void keysDoNotOverlapAndFillTheRows() {
        float area = 0;
        for (int i = 0; i < b.keys.size(); i++) {
            Board.Key k = b.keys.get(i);
            float width = k.block == Board.MAIN ? Board.MAIN_WIDTH : k.block == Board.NAV ? Board.NAV_WIDTH : Board.PAD_WIDTH;
            assertTrue(k.name, k.x >= 0 && k.x + k.w <= width && k.y + k.h <= Board.ROWS);
            if (k.scan == Board.ISO_SCAN) continue;
            if (k.block == Board.MAIN && k.y > 0) area += k.w;
            for (int j = 0; j < i; j++) {
                Board.Key o = b.keys.get(j);
                boolean apart = o.block != k.block || o.x + o.w <= k.x || k.x + k.w <= o.x || o.y + o.h <= k.y || k.y + k.h <= o.y;
                assertTrue(k.name + " and " + o.name, apart);
            }
        }
        assertEquals(75, area, .001);  // five full rows of 15
    }

    /** Scan codes from Linux input-event-codes.h. */
    @Test public void placesFollowTheScanCode() {
        assertEquals("Q", at(16, KeyEvent.KEYCODE_A));   // a French keyboard sends A from the place of Q
        assertEquals("P", at(25, 0));
        assertEquals("]", at(27, 0));
        assertEquals("L", at(38, 0));
        assertEquals("'", at(40, 0));
        assertEquals("M", at(50, 0));
        assertEquals("/", at(53, 0));
        assertEquals("0", at(11, 0));
        assertEquals("=", at(13, 0));
        assertEquals("F10", at(68, 0));
        assertEquals("F11", at(87, 0));
        assertEquals("F12", at(88, 0));
        assertEquals("Numpad 7", at(71, 0));
        assertEquals("Numpad 9", at(73, 0));
        assertEquals("Numpad 4", at(75, 0));
        assertEquals("Numpad 3", at(81, 0));
        assertEquals("Numpad Enter", at(96, 0));
        assertEquals("<", at(86, KeyEvent.KEYCODE_BACKSLASH));
    }

    @Test public void withoutScanCodeTheKeyCodeCounts() {
        assertEquals("Z", at(0, KeyEvent.KEYCODE_Z));
        assertEquals("5", at(0, KeyEvent.KEYCODE_5));
        assertEquals("\\", at(0, KeyEvent.KEYCODE_BACKSLASH));
        assertEquals("Numpad 5", at(0, KeyEvent.KEYCODE_NUMPAD_5));
        assertEquals("F12", at(0, KeyEvent.KEYCODE_F12));
        assertEquals("Delete", at(0, KeyEvent.KEYCODE_FORWARD_DEL));
        assertEquals("Backspace", at(0, KeyEvent.KEYCODE_DEL));
        assertEquals(null, at(0, KeyEvent.KEYCODE_VOLUME_UP));
        assertEquals("Volume", "Volume up", Board.nameOf("KEYCODE_VOLUME_UP", KeyEvent.KEYCODE_VOLUME_UP, 115));
        assertEquals("Play pause", Board.nameOf("KEYCODE_MEDIA_PLAY_PAUSE", 85, 164));
        assertEquals("#240", Board.nameOf("KEYCODE_UNKNOWN", KeyEvent.KEYCODE_UNKNOWN, 240));
        assertEquals("#1001", Board.nameOf("1001", 1001, 5));
    }

    @Test public void countsKeysAndHowManyAreHeldAtOnce() {
        int a = b.down(3, 30, KeyEvent.KEYCODE_A, "");
        b.down(3, 31, KeyEvent.KEYCODE_S, "");
        b.down(3, 32, KeyEvent.KEYCODE_D, "");
        assertTrue(b.isHeld(a));
        b.up(3, 30, KeyEvent.KEYCODE_A);
        assertFalse(b.isHeld(a));
        b.down(3, 30, KeyEvent.KEYCODE_A, "");           // the same key again is not a new one
        assertEquals(3, b.count());
        assertEquals(3, b.most);
        assertEquals(-1, b.down(3, 115, KeyEvent.KEYCODE_VOLUME_UP, "Volume up"));
        assertEquals(4, b.count());
        assertEquals(4, b.most);
        b.letGo();
        assertFalse(b.isHeld(a));
        assertEquals(4, b.count());
        b.startAgain();
        assertEquals(0, b.count());
        assertEquals(0, b.most);
    }

    @Test public void theEuropeanKeyAppearsWhenPressed() {
        int i = b.find(Board.ISO_SCAN, 0), shift = b.find("Left Shift");
        assertFalse(b.isShown(i));
        assertEquals(2.25f, b.keys.get(shift).w, 0);
        b.down(3, Board.ISO_SCAN, KeyEvent.KEYCODE_BACKSLASH, "");
        assertTrue(b.isShown(i));
        assertEquals(b.keys.get(i).x, b.keys.get(shift).w, 0);
    }
}
