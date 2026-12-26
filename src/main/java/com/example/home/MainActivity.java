package com.example.home;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private TextView timer;
    private boolean timerShown = false;
    private boolean calendarOpen = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        public void run() {
            updateTimer();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        setTheme(android.R.style.Theme_DeviceDefault_Light_NoActionBar);
        super.onCreate(state);
        prefs = getSharedPreferences("log", MODE_PRIVATE);
        showMain();
    }

    @Override
    protected void onResume() {
        super.onResume();
        tick.run();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    @Override
    public void onBackPressed() {
        if (calendarOpen) showMain();
        else super.onBackPressed();
    }

    // Главный экран: календарь, круглая кнопка, таймер
    private void showMain() {
        calendarOpen = false;
        LinearLayout root = screen();

        TextView calendar = box("календарь");
        calendar.setOnClickListener(v -> showCalendar());
        root.addView(calendar, size(dp(170), dp(56), Gravity.START));

        TextView play = new TextView(this);
        play.setText("\u25B6\uFE0E");
        play.setTextSize(80);
        play.setTextColor(Color.BLACK);
        play.setGravity(Gravity.CENTER);
        GradientDrawable circle = border();
        circle.setShape(GradientDrawable.OVAL);
        play.setBackground(circle);
        play.setOnClickListener(v -> mark());
        LinearLayout.LayoutParams p = size(dp(180), dp(180), Gravity.CENTER_HORIZONTAL);
        p.setMargins(0, dp(90), 0, dp(40));
        root.addView(play, p);

        TextView timerButton = box("таймер");
        timerButton.setOnClickListener(v -> {
            timerShown = !timerShown;
            updateTimer();
        });
        root.addView(timerButton, size(dp(140), dp(56), Gravity.START));

        timer = new TextView(this);
        timer.setTextSize(24);
        timer.setTextColor(Color.BLACK);
        timer.setPadding(0, dp(16), 0, 0);
        root.addView(timer);

        setContentView(root);
        updateTimer();
    }

    // Экран календаря: карточки дней по две в ряд
    private void showCalendar() {
        calendarOpen = true;
        LinearLayout root = screen();

        TextView back = box("\u2190 назад");
        back.setOnClickListener(v -> showMain());
        root.addView(back, size(dp(140), dp(48), Gravity.START));

        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null;
        int count = 0;
        SimpleDateFormat key = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        for (Map.Entry<String, Long> e : totals().entrySet()) {
            if (count % 2 == 0) {
                row = new LinearLayout(this);
                grid.addView(row);
            }
            String date = e.getKey();
            long minutes = e.getValue() / 60000;
            TextView card = box(date.substring(8) + "." + date.substring(5, 7)
                    + "\n" + minutes / 60 + " ч " + minutes % 60 + " м");
            if (date.equals(key.format(new Date()))) card.append("\nсегодня");
            LinearLayout.LayoutParams c = new LinearLayout.LayoutParams(0, dp(120), 1);
            c.setMargins(dp(8), dp(8), dp(8), dp(8));
            row.addView(card, c);
            count++;
        }
        if (count % 2 == 1) {
            row.addView(new TextView(this), new LinearLayout.LayoutParams(0, 1, 1));
        }
        if (count == 0) grid.addView(box("Пока нет отметок"));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(grid);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView undo = box("удалить последнюю отметку");
        undo.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage("Удалить последнюю отметку?")
                .setPositiveButton("Удалить", (d, w) -> {
                    String s = log();
                    if (s.isEmpty()) return;
                    save(s.substring(0, s.lastIndexOf(';', s.length() - 2) + 1));
                    showCalendar();
                })
                .setNegativeButton("Отмена", null)
                .show());
        root.addView(undo, new LinearLayout.LayoutParams(-1, dp(48)));

        setContentView(root);
    }

    private void mark() {
        final long time = System.currentTimeMillis();
        new AlertDialog.Builder(this)
                .setTitle("Что отметить?")
                .setItems(new String[]{"Дома", "Из дома"}, (d, which) -> {
                    save(log() + time + "," + (which == 0 ? 1 : 0) + ";");
                    updateTimer();
                })
                .show();
    }

    // Время, с которого вы дома, или -1
    private long homeSince() {
        long start = -1;
        for (String entry : log().split(";")) {
            if (entry.isEmpty()) continue;
            String[] p = entry.split(",");
            if (p[1].equals("0")) start = -1;
            else if (start < 0) start = Long.parseLong(p[0]);
        }
        return start;
    }

    private void updateTimer() {
        if (timer == null) return;
        if (!timerShown) {
            timer.setText("");
            return;
        }
        long start = homeSince();
        if (start < 0) {
            timer.setText("Сейчас вы не дома");
            return;
        }
        long s = (System.currentTimeMillis() - start) / 1000;
        timer.setText(String.format(Locale.US, "Дома уже %02d:%02d:%02d",
                s / 3600, s / 60 % 60, s % 60));
    }

    private TreeMap<String, Long> totals() {
        TreeMap<String, Long> totals = new TreeMap<>(Collections.reverseOrder());
        long start = -1;
        for (String entry : log().split(";")) {
            if (entry.isEmpty()) continue;
            String[] p = entry.split(",");
            long time = Long.parseLong(p[0]);
            if (p[1].equals("1")) {
                if (start < 0) start = time;
            } else if (start >= 0) {
                add(totals, start, time);
                start = -1;
            }
        }
        if (start >= 0) add(totals, start, System.currentTimeMillis());
        return totals;
    }

    // В 00:00 начинается новый день
    private void add(Map<String, Long> totals, long from, long to) {
        SimpleDateFormat day = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        while (from < to) {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(from);
            c.set(Calendar.HOUR_OF_DAY, 0);
            c.set(Calendar.MINUTE, 0);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            c.add(Calendar.DAY_OF_MONTH, 1);
            long end = Math.min(to, c.getTimeInMillis());
            totals.merge(day.format(new Date(from)), end - from, Long::sum);
            from = end;
        }
    }

    private String log() {
        return prefs.getString("log", "");
    }

    private void save(String s) {
        prefs.edit().putString("log", s).apply();
    }

    private LinearLayout screen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        root.setFitsSystemWindows(true);
        root.setPadding(dp(16), dp(16), dp(16), dp(16));
        return root;
    }

    private TextView box(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(20);
        t.setTextColor(Color.BLACK);
        t.setGravity(Gravity.CENTER);
        t.setBackground(border());
        return t;
    }

    private GradientDrawable border() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.WHITE);
        g.setStroke(dp(3), Color.BLACK);
        return g;
    }

    private LinearLayout.LayoutParams size(int width, int height, int gravity) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width, height);
        p.gravity = gravity;
        return p;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
