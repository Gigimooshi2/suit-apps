package com.suit.pingpongscore;

import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

/** Table tennis scoreboard: tap a side to add a point; tracks the server, games won and win-by-two. */
public class MainActivity extends BaseActivity {

    private SharedPreferences prefs;
    private final Game game = new Game();
    private final String[] names = new String[2];
    private boolean swapped;

    private final View[] panel = new View[2];
    private final TextView[] nameV = new TextView[2], scoreV = new TextView[2], gamesV = new TextView[2], serveV = new TextView[2];
    private Button targetBtn, serverBtn, undoBtn, newGameBtn;
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setup(R.layout.main_activity);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        prefs = getSharedPreferences("pingpong", MODE_PRIVATE);
        game.restore(prefs.getString("game", ""));
        swapped = prefs.getBoolean("swapped", false);
        names[0] = prefs.getString("name0", getString(R.string.p1));
        names[1] = prefs.getString("name1", getString(R.string.p2));
        String demo = getIntent().getStringExtra("demo");
        if (demo != null) game.restore(demo);

        panel[0] = findViewById(R.id.left);
        panel[1] = findViewById(R.id.right);
        for (int i = 0; i < 2; i++) {
            final int side = i;
            nameV[i] = panel[i].findViewById(R.id.name);
            scoreV[i] = panel[i].findViewById(R.id.score);
            gamesV[i] = panel[i].findViewById(R.id.games);
            serveV[i] = panel[i].findViewById(R.id.serve);
            panel[i].setOnClickListener(v -> { game.point(player(side)); show(); });
            panel[i].findViewById(R.id.minus).setOnClickListener(v -> { game.minus(player(side)); show(); });
            nameV[i].setOnClickListener(v -> rename(player(side)));
        }
        targetBtn = findViewById(R.id.targetBtn);
        serverBtn = findViewById(R.id.serverBtn);
        undoBtn = findViewById(R.id.undo);
        newGameBtn = findViewById(R.id.newGame);
        status = findViewById(R.id.status);
        targetBtn.setOnClickListener(v -> { game.toggleTarget(); show(); });
        serverBtn.setOnClickListener(v -> { game.switchFirstServer(); show(); });
        findViewById(R.id.swapBtn).setOnClickListener(v -> { swapped = !swapped; show(); });
        undoBtn.setOnClickListener(v -> { game.undo(); show(); });
        newGameBtn.setOnClickListener(v -> { game.nextGame(); show(); });
        findViewById(R.id.reset).setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage(R.string.reset_q)
                .setPositiveButton(android.R.string.ok, (dlg, w) -> { game.resetMatch(); show(); })
                .setNegativeButton(android.R.string.cancel, null)
                .show());
        arrange();
        show();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        arrange();
    }

    /** Portrait stacks name, score and the minus button; landscape puts them side by side so the score stays big. */
    private void arrange() {
        boolean land = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        int wrap = LinearLayout.LayoutParams.WRAP_CONTENT, match = LinearLayout.LayoutParams.MATCH_PARENT;
        for (int i = 0; i < 2; i++) {
            LinearLayout p = (LinearLayout) panel[i];
            p.setOrientation(land ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
            p.setGravity(land ? Gravity.CENTER_VERTICAL : Gravity.CENTER_HORIZONTAL);
            View info = p.findViewById(R.id.info);
            LinearLayout.LayoutParams a = (LinearLayout.LayoutParams) info.getLayoutParams();
            a.width = land ? 0 : match;
            a.height = wrap;
            a.weight = land ? 1f : 0f;
            info.setLayoutParams(a);
            LinearLayout.LayoutParams b = (LinearLayout.LayoutParams) scoreV[i].getLayoutParams();
            b.width = land ? 0 : match;
            b.height = land ? match : 0;
            b.weight = land ? 1.2f : 1f;
            scoreV[i].setLayoutParams(b);
        }
    }

    /** The player shown on a side of the screen (sides can be swapped, as players change ends). */
    private int player(int side) {
        return swapped ? 1 - side : side;
    }

    private void show() {
        int winner = game.winner();
        int server = game.server();
        for (int side = 0; side < 2; side++) {
            int p = player(side);
            nameV[side].setText(names[p]);
            scoreV[side].setText(String.valueOf(game.score[p]));
            gamesV[side].setText(getString(R.string.games, game.games[p]));
            serveV[side].setText("\u25CF " + getString(R.string.serve));
            serveV[side].setVisibility(winner < 0 && server == p ? View.VISIBLE : View.INVISIBLE);
        }
        targetBtn.setText(getString(R.string.game_to, game.target));
        boolean fresh = game.score[0] == 0 && game.score[1] == 0;
        targetBtn.setEnabled(fresh);
        serverBtn.setEnabled(fresh);
        undoBtn.setEnabled(game.canUndo());
        newGameBtn.setEnabled(winner >= 0);
        if (winner >= 0) status.setText(getString(R.string.wins, names[winner]));
        else if (game.deuce()) status.setText(R.string.deuce);
        else status.setText(R.string.hint);
        prefs.edit().putString("game", game.save()).putBoolean("swapped", swapped)
                .putString("name0", names[0]).putString("name1", names[1]).apply();
    }

    private void rename(int p) {
        EditText edit = new EditText(this);
        edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        edit.setText(names[p]);
        edit.setSelectAllOnFocus(true);
        FrameLayout box = new FrameLayout(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(edit);
        // Close the keyboard with the dialog, or it would stay open and squeeze the scores off the screen.
        Runnable hideKeyboard = () -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(edit.getWindowToken(), 0);
        };
        new AlertDialog.Builder(this)
                .setTitle(R.string.player_name)
                .setView(box)
                .setPositiveButton(android.R.string.ok, (dlg, w) -> {
                    hideKeyboard.run();
                    String s = edit.getText().toString().trim();
                    if (s.length() > 20) s = s.substring(0, 20);
                    names[p] = s.isEmpty() ? getString(p == 0 ? R.string.p1 : R.string.p2) : s;
                    show();
                })
                .setNegativeButton(android.R.string.cancel, (dlg, w) -> hideKeyboard.run())
                .setOnCancelListener(dlg -> hideKeyboard.run())
                .show();
    }
}
