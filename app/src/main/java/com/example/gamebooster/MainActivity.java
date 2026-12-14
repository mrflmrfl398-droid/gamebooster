package com.example.gamebooster;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeMap;

public class MainActivity extends Activity {
    private final ArrayDeque<String> queue = new ArrayDeque<>();
    private final Set<String> selected = new HashSet<>();
    private SharedPreferences prefs;
    private TextView ram;
    private boolean leftApp = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("booster", MODE_PRIVATE);
        selected.addAll(prefs.getStringSet("apps", new HashSet<>()));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 48, 32, 32);

        ram = new TextView(this);
        ram.setTextSize(20);
        root.addView(ram);

        Button boost = new Button(this);
        boost.setText("BOOST");
        boost.setOnClickListener(v -> boost());
        root.addView(boost);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        root.addView(scroll);
        setContentView(root);

        // Installed apps that have a launcher icon, sorted by name
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        TreeMap<String, String> apps = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (ResolveInfo r : getPackageManager().queryIntentActivities(launcher, 0)) {
            ApplicationInfo info = r.activityInfo.applicationInfo;
            if ((info.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
            if (info.packageName.equals(getPackageName())) continue;
            String label = info.loadLabel(getPackageManager()).toString();
            apps.put(label + " (" + info.packageName + ")", info.packageName);
        }

        for (String name : apps.keySet()) {
            String pkg = apps.get(name);
            CheckBox box = new CheckBox(this);
            box.setText(name);
            box.setChecked(selected.contains(pkg));
            box.setOnCheckedChangeListener((b, on) -> {
                if (on) selected.add(pkg); else selected.remove(pkg);
                prefs.edit().putStringSet("apps", new HashSet<>(selected)).apply();
            });
            list.addView(box);
        }
    }

    private void boost() {
        if (selected.isEmpty()) {
            Toast.makeText(this, "Close karanna apps select karanna", Toast.LENGTH_SHORT).show();
            return;
        }
        if (Build.VERSION.SDK_INT < 34) {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            for (String pkg : selected) am.killBackgroundProcesses(pkg);
            Toast.makeText(this, "Background processes close kala", Toast.LENGTH_SHORT).show();
            showRam();
        } else {
            // Android 14+ does not let an app kill other apps: open each App info page instead
            queue.clear();
            queue.addAll(selected);
            Toast.makeText(this, "Force stop obala, back yanna", Toast.LENGTH_LONG).show();
            openNext();
        }
    }

    private void openNext() {
        while (!queue.isEmpty()) {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + queue.poll()));
            if (i.resolveActivity(getPackageManager()) != null) {
                startActivity(i);
                return;
            }
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        leftApp = true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        showRam();
        if (leftApp) {
            leftApp = false;
            openNext();
        }
    }

    private void showRam() {
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);
        ram.setText("Free RAM: " + m.availMem / 1048576 + " MB / " + m.totalMem / 1048576 + " MB");
    }
}
