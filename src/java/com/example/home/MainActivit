package com.example.home;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private TextView text;
    private final Handler handler = new Handler(Looper.getMainLooper());
    // Обновляем экран раз в минуту, в том числе после полуночи
    private final Runnable tick = new Runnable() {
        public void run() {
            show();
            handler.postDelayed(this, 60000);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("log", MODE_PRIVATE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setPadding(48, 48, 48, 48);

        Button mark = new Button(this);
        mark.setText("Отметить время");
        mark.setTextSize(22);
        mark.setOnClickListener(v -> {
            long time = System.currentTimeMillis(); // время нажатия кнопки
            new AlertDialog.Builder(this)
                .setTitle("Что отметить?")
                .setItems(new String[]{"Дома", "Из дома"}, (d, which) -> {
                    save(log() + time + "," + (which == 0 ? 1 : 0) + ";");
                    show();
                })
                .show();
        });

        Button undo = new Button(this);
        undo.setText("Удалить последнюю отметку");
        undo.setOnClickListener(v -> new AlertDialog.Builder(this)
            .setMessage("Удалить последнюю отметку?")
            .setPositiveButton("Удалить", (d, w) -> {
                String s = log();
                if (s.isEmpty()) return;
                save(s.substring(0, s.lastIndexOf(';', s.length() - 2) + 1));
                show();
            })
            .setNegativeButton("Отмена", null)
            .show());

        text = new TextView(this);
        text.setTextSize(16);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(text);

        root.addView(mark);
        root.addView(undo);
        root.addView(scroll);
        setContentView(root);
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

    private String log() { return prefs.getString("log", ""); }

    private void save(String s) { prefs.edit().putString("log", s).apply(); }

    private void show() {
        SimpleDateFormat day = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat full = new SimpleDateFormat("dd.MM HH:mm", Locale.US);
        TreeMap<String, Long> totals = new TreeMap<>(Collections.reverseOrder());
        StringBuilder marks = new StringBuilder();
        long start = -1;

        for (String entry : log().split(";")) {
            if (entry.isEmpty()) continue;
            String[] p = entry.split(",");
            long time = Long.parseLong(p[0]);
            boolean home = p[1].equals("1");
            marks.insert(0, full.format(new Date(time)) + (home ? "  дома\n" : "  из дома\n"));
            if (home && start < 0) start = time;
            if (!home && start >= 0) {
                add(totals, day, start, time);
                start = -1;
            }
        }
        if (start >= 0) add(totals, day, start, System.currentTimeMillis());

        StringBuilder out = new StringBuilder("\nДома по дням:\n");
        String today = day.format(new Date());
        for (Map.Entry<String, Long> e : totals.entrySet()) {
            long minutes = e.getValue() / 60000;
            out.append(e.getKey().equals(today) ? "Сегодня" : e.getKey())
               .append(": ").append(minutes / 60).append(" ч ").append(minutes % 60).append(" мин\n");
        }
        text.setText(out.append("\nОтметки:\n").append(marks));
    }

    // Делим время по суткам: в 00:00 начинается новый день
    private void add(Map<String, Long> totals, SimpleDateFormat day, long from, long to) {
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
}
