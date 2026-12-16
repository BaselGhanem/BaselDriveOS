package com.baselghanem.driveos;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

final class ReleaseNotesDialog {
    private final MainActivity activity;
    private final SharedPreferences prefs;
    private final String key = ReleaseNotes.key(BuildConfig.VERSION_NAME);
    private final String notes;
    private AlertDialog dialog;
    ReleaseNotesDialog(MainActivity activity) {
        this.activity = activity;
        prefs = activity.getSharedPreferences("drive_release_notes", 0);
        notes = load();
    }
    private String load() {
        String flavor = BuildConfig.IS_CAR ? "automotive" : "companion";
        String path = "release-notes/" + flavor + "/" + BuildConfig.VERSION_NAME + ".txt";
        try (InputStream stream = activity.getAssets().open(path);
             ByteArrayOutputStream result = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[2048];
            for (int n; (n = stream.read(buffer)) != -1;) {
                if (result.size() + n > 32768) return null;
                result.write(buffer, 0, n);
            }
            return new String(result.toByteArray(), StandardCharsets.UTF_8).trim();
        } catch (java.io.IOException missing) { return null; }
    }
    void update(boolean active, boolean safe) {
        if (!active || !safe) { dismiss(); return; }
        if (dialog != null || activity.isFinishing() || activity.isDestroyed()
                || !ReleaseNotes.eligible(prefs.getBoolean(key, false), notes, active, safe)) return;
        dialog = new AlertDialog.Builder(activity)
                .setTitle("شو تغير بنسخة " + BuildConfig.VERSION_NAME + "؟")
                .setMessage(notes)
                .setPositiveButton("تمام", (d, w) -> prefs.edit().putBoolean(key, true).commit())
                .setCancelable(false)
                .create();
        dialog.setOnDismissListener(d -> dialog = null);
        dialog.show();
        dialog.getWindow().getDecorView().setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
    }
    void dismiss() {
        if (dialog != null) dialog.dismiss();
    }
    boolean showing() { return dialog != null; }
}
