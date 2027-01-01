package com.suit.headphonealarm;

import android.content.ContentResolver;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** The sounds an alarm can ring with: the built-in ones, and one the user brings from the phone. */
final class Sounds {

    static final String CLASSIC = "classic";
    /** The user's own sound. The app keeps its own copy, so moving or deleting the original does no harm. */
    static final String OWN = "own";

    /** Built-in sounds, in the order they are listed. The saved setting is the key, so the order can change. */
    static final String[] KEYS = {CLASSIC, "chime", "bells", "marimba", "harp", "musicbox", "birds", "digital"};
    private static final int[] NAMES = {R.string.sound_classic, R.string.sound_chime, R.string.sound_bells, R.string.sound_marimba,
            R.string.sound_harp, R.string.sound_musicbox, R.string.sound_birds, R.string.sound_digital};
    private static final int[] FILES = {R.raw.alarm, R.raw.chime, R.raw.bells, R.raw.marimba,
            R.raw.harp, R.raw.musicbox, R.raw.birds, R.raw.digital};

    private static final long MAX_BYTES = 60L * 1024 * 1024;

    /** True while a sound from the phone is being copied (it can come from a slow place, like a cloud drive). */
    static volatile boolean copying;

    private Sounds() { }

    static String chosen(Context c) {
        String key = Alarms.prefs(c).getString("sound", CLASSIC);
        return OWN.equals(key) && !hasOwn(c) ? CLASSIC : key;
    }

    static void choose(Context c, String key) {
        Alarms.prefs(c).edit().putString("sound", key).apply();
    }

    static String name(Context c, String key) {
        if (OWN.equals(key)) {
            String name = Alarms.prefs(c).getString("ownName", "");
            return name.isEmpty() ? c.getString(R.string.my_sound) : name;
        }
        return c.getString(NAMES[index(key)]);
    }

    static boolean hasOwn(Context c) {
        return ownFile(c).length() > 0;
    }

    private static File ownFile(Context c) {
        return new File(c.getFilesDir(), "own_sound");
    }

    private static int index(String key) {
        for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(key)) return i;
        return 0;
    }

    /** A looping player, ready to start. If the sound can't be played, the classic one takes its place. */
    static MediaPlayer prepare(Context c, String key, int usage) throws IOException {
        try {
            return prepareOnly(c, key, usage);
        } catch (IOException | RuntimeException e) {
            return prepareOnly(c, CLASSIC, usage);
        }
    }

    private static MediaPlayer prepareOnly(Context c, String key, int usage) throws IOException {
        if (OWN.equals(key)) return prepareFile(ownFile(c), usage);
        MediaPlayer p = newPlayer(usage);
        try (AssetFileDescriptor f = c.getResources().openRawResourceFd(FILES[index(key)])) {
            p.setDataSource(f.getFileDescriptor(), f.getStartOffset(), f.getLength());
            p.prepare();
            return p;
        } catch (IOException | RuntimeException e) {
            p.release();
            throw e;
        }
    }

    private static MediaPlayer prepareFile(File file, int usage) throws IOException {
        MediaPlayer p = newPlayer(usage);
        try (FileInputStream in = new FileInputStream(file)) {
            p.setDataSource(in.getFD());
            p.prepare();
            return p;
        } catch (IOException | RuntimeException e) {
            p.release();
            throw e;
        }
    }

    private static MediaPlayer newPlayer(int usage) {
        MediaPlayer p = new MediaPlayer();
        p.setAudioAttributes(new AudioAttributes.Builder().setUsage(usage)
                .setContentType(usage == AudioAttributes.USAGE_MEDIA ? AudioAttributes.CONTENT_TYPE_MUSIC
                        : AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        p.setLooping(true);
        return p;
    }

    /**
     * Copies a sound the user picked into the app and makes it the alarm sound. Slow, so not for the main thread.
     * A file that is not a sound this phone can play is refused, and the sound chosen before stays as it was.
     */
    static boolean takeOwn(Context c, Uri from) {
        File fresh = new File(c.getFilesDir(), "own_sound.new");
        MediaPlayer check = null;
        try {
            copy(c.getContentResolver(), from, fresh);
            check = prepareFile(fresh, AudioAttributes.USAGE_MEDIA);
            if (check.getDuration() == 0 || !hasAudio(check)) return false;
            String name = displayName(c.getContentResolver(), from);
            if (!fresh.renameTo(ownFile(c))) return false;
            Alarms.prefs(c).edit().putString("ownName", name).putString("sound", OWN).commit();
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        } finally {
            if (check != null) check.release();
            fresh.delete();
        }
    }

    private static boolean hasAudio(MediaPlayer p) {
        try {
            for (MediaPlayer.TrackInfo t : p.getTrackInfo()) {
                if (t.getTrackType() == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO) return true;
            }
            return false;
        } catch (RuntimeException e) {
            return true;   // The phone won't say. It could open the file, so trust that.
        }
    }

    private static void copy(ContentResolver r, Uri from, File to) throws IOException {
        try (InputStream in = r.openInputStream(from); OutputStream out = new FileOutputStream(to)) {
            if (in == null) throw new IOException("nothing to read");
            byte[] buffer = new byte[64 * 1024];
            long total = 0;
            for (int n; (n = in.read(buffer)) > 0; ) {
                total += n;
                if (total > MAX_BYTES) throw new IOException("too big");
                out.write(buffer, 0, n);
            }
        }
    }

    /** The file's name without its ending, as shown in the list. */
    private static String displayName(ContentResolver r, Uri uri) {
        String name = null;
        try (Cursor q = r.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (q != null && q.moveToFirst()) name = q.getString(0);
        } catch (RuntimeException ignored) {
        }
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        return (dot > 0 && name.length() - dot <= 5 ? name.substring(0, dot) : name).trim();
    }
}
