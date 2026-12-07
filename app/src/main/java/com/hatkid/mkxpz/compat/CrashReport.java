package com.hatkid.mkxpz.compat;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;

import com.hatkid.mkxpz.AppPaths;
import com.hatkid.mkxpz.ui.Ui;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * RMXP Player: crash diagnostics.
 *
 * The game runs in its own process (":game"). A native crash there just
 * drops the user back to the library without any message. So:
 *  - the game process mirrors its own log (logcat) into a file while it runs,
 *  - the library checks Android's record of why the game process ended and,
 *    after a crash, offers to save/share a report (log + exit reason).
 */
public final class CrashReport
{
    private static final String TAG = "RMXP-Crash";
    private static final String PREFS = "rmxp_player";
    private static final String KEY_SEEN = "last_exit_seen";

    private CrashReport() {}

    static File liveLog(Context ctx)
    {
        return new File(AppPaths.runtime(ctx), "game_live.log");
    }

    static File stderrLog(Context ctx)
    {
        return new File(AppPaths.runtime(ctx), "game_stderr.log");
    }

    // keeps the redirected stderr open for the life of the process
    private static FileOutputStream sStderr;

    /** Called in the game process before the engine starts. */
    public static void startGameLog(Context ctx)
    {
        // Native stderr/stdout into a file: Ruby prints its crash report
        // ("[BUG] Segmentation fault", Ruby and C backtrace) there
        try {
            sStderr = new FileOutputStream(stderrLog(ctx));
            android.system.Os.dup2(sStderr.getFD(), 2);
            android.system.Os.dup2(sStderr.getFD(), 1);
        } catch (Throwable t) {
            Log.w(TAG, "cannot redirect stderr", t);
        }
        try {
            File f = liveLog(ctx);
            f.delete();
            Runtime.getRuntime().exec(new String[] {
                "logcat", "-b", "main,system,crash", "-v", "time", "-f", f.getAbsolutePath(),
                "--pid=" + android.os.Process.myPid()});
        } catch (Exception e) {
            Log.w(TAG, "cannot start game log", e);
        }
    }

    /** Called by the library when it comes back to the front. */
    public static void checkLastGameExit(final Activity a)
    {
        if (Build.VERSION.SDK_INT < 30)
            return;
        try {
            ActivityManager am = (ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE);
            List<ApplicationExitInfo> list = am.getHistoricalProcessExitReasons(a.getPackageName(), 0, 10);
            SharedPreferences p = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            long seen = p.getLong(KEY_SEEN, 0);
            ApplicationExitInfo crash = null;
            long newest = seen;
            for (ApplicationExitInfo e : list) {
                if (e.getProcessName() == null || !e.getProcessName().endsWith(":game"))
                    continue;
                if (e.getTimestamp() <= seen)
                    continue;
                newest = Math.max(newest, e.getTimestamp());
                int r = e.getReason();
                // a normal quit ends with System.exit(0) or by the user
                boolean normal = (r == ApplicationExitInfo.REASON_EXIT_SELF && e.getStatus() == 0)
                    || r == ApplicationExitInfo.REASON_USER_REQUESTED
                    || r == ApplicationExitInfo.REASON_USER_STOPPED
                    || r == ApplicationExitInfo.REASON_PACKAGE_UPDATED
                    || r == ApplicationExitInfo.REASON_OTHER
                    || r == ApplicationExitInfo.REASON_LOW_MEMORY
                    || r == ApplicationExitInfo.REASON_FREEZER;
                if (crash == null && !normal)
                    crash = e;
            }
            if (newest != seen)
                p.edit().putLong(KEY_SEEN, newest).apply();
            if (crash == null)
                return;

            final ApplicationExitInfo info = crash;
            final File report = writeReport(a, info);
            String reason = reasonText(info.getReason());
            Ui.dialog(a).setTitle("Das Spiel ist abgestürzt")
                .setMessage(reason + "\n\nEin Absturzbericht wurde gespeichert:\n"
                    + (report != null ? report.getAbsolutePath() : "(konnte nicht gespeichert werden)")
                    + "\n\nSchick ihn mir, dann kann ich den Fehler finden.")
                .setPositiveButton("Bericht teilen", (d, w) -> share(a, report))
                .setNegativeButton("Schließen", null)
                .show();
        } catch (Throwable t) {
            Log.w(TAG, "exit check failed", t);
        }
    }

    private static String reasonText(int r)
    {
        switch (r) {
            case ApplicationExitInfo.REASON_CRASH_NATIVE: return "Absturz in der Engine (nativer Fehler).";
            case ApplicationExitInfo.REASON_CRASH: return "Absturz im App-Code (Java-Fehler).";
            case ApplicationExitInfo.REASON_ANR: return "Das Spiel hat nicht mehr reagiert.";
            case ApplicationExitInfo.REASON_SIGNALED: return "Das Spiel wurde vom System beendet (Signal).";
            case ApplicationExitInfo.REASON_EXIT_SELF: return "Die Engine hat sich mit einem Fehlercode beendet.";
            default: return "Das Spiel konnte nicht gestartet werden.";
        }
    }

    private static File writeReport(Context ctx, ApplicationExitInfo info)
    {
        String stamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.ROOT).format(new Date(info.getTimestamp()));
        File out = new File(AppPaths.documents(ctx), "RMXP-Player-Absturz-" + stamp + ".txt");
        try (OutputStream os = new FileOutputStream(out)) {
            String head = "RMXP Player Absturzbericht\n"
                + "Gerät: " + Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE
                + " (API " + Build.VERSION.SDK_INT + "), ABI " + Build.SUPPORTED_ABIS[0] + "\n"
                + "Zeit: " + stamp + "\nGrund: " + info.getReason() + " / " + info.getDescription()
                + "\nStatus: " + info.getStatus() + "\n\n";
            os.write(head.getBytes("UTF-8"));
            // Java crash: stack trace; ANR: thread dump; native crash: tombstone
            // (protobuf; its readable strings contain the backtrace)
            try (InputStream in = info.getTraceInputStream()) {
                if (in != null) {
                    os.write("--- Trace ---\n".getBytes("UTF-8"));
                    if (info.getReason() == ApplicationExitInfo.REASON_CRASH_NATIVE)
                        printableStrings(in, os);
                    else
                        copy(in, os);
                    os.write("\n".getBytes("UTF-8"));
                }
            } catch (Exception ignored) {}
            File err = stderrLog(ctx);
            if (err.isFile() && err.length() > 0) {
                os.write("--- Ausgabe der Engine (stderr) ---\n".getBytes("UTF-8"));
                try (InputStream in = new java.io.FileInputStream(err)) {
                    copy(in, os);
                }
                os.write("\n".getBytes("UTF-8"));
            }
            File[] confs = AppPaths.runtime(ctx).listFiles((d, n) -> n.startsWith("launch_") && n.endsWith(".json"));
            if (confs != null)
                for (File c : confs) {
                    os.write(("--- " + c.getName() + " ---\n").getBytes("UTF-8"));
                    try (InputStream in = new java.io.FileInputStream(c)) {
                        copy(in, os);
                    }
                    os.write("\n".getBytes("UTF-8"));
                }
            File log = liveLog(ctx);
            if (log.isFile()) {
                os.write("--- Log des Spielprozesses ---\n".getBytes("UTF-8"));
                try (InputStream in = new java.io.FileInputStream(log)) {
                    copy(in, os);
                }
            }
            return out;
        } catch (Exception e) {
            Log.w(TAG, "cannot write report", e);
            return null;
        }
    }

    private static void share(Activity a, File f)
    {
        if (f == null)
            return;
        try {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_STREAM, com.hatkid.mkxpz.provider.FilesProvider.uriFor(a, f));
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(share, "Absturzbericht teilen"));
        } catch (Exception e) {
            android.widget.Toast.makeText(a, f.getAbsolutePath(), android.widget.Toast.LENGTH_LONG).show();
        }
    }

    /** Like the Unix "strings" tool: runs of at least 4 printable bytes. */
    private static void printableStrings(InputStream in, OutputStream out) throws java.io.IOException
    {
        byte[] buf = new byte[65536];
        java.io.ByteArrayOutputStream cur = new java.io.ByteArrayOutputStream();
        int r;
        while ((r = in.read(buf)) > 0) {
            for (int i = 0; i < r; i++) {
                int b = buf[i] & 0xFF;
                if (b >= 0x20 && b < 0x7F) {
                    cur.write(b);
                } else {
                    if (cur.size() >= 4) {
                        cur.writeTo(out);
                        out.write('\n');
                    }
                    cur.reset();
                }
            }
        }
        if (cur.size() >= 4)
            cur.writeTo(out);
    }

    private static void copy(InputStream in, OutputStream out) throws java.io.IOException
    {
        byte[] buf = new byte[65536];
        int r;
        while ((r = in.read(buf)) > 0)
            out.write(buf, 0, r);
    }
}
