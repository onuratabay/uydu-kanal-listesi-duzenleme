package com.tvkanallari.app;

import android.accessibilityservice.AccessibilityService;
import android.annotation.TargetApi;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Yalnız kullanıcı isteğiyle başlayan, sınırlandırılmış LiveTV ekran işlemleri.
 * Ekran/odak beklenenden farklıysa yeni tuş gönderilmez. Süreç yeniden başlarsa devam edilmez.
 */
public final class TvAccessibilityService extends AccessibilityService {
    private static TvAccessibilityService instance;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable step = this::tick;
    private final LinkedHashMap<String, TvScreen.Row> scanned = new LinkedHashMap<>();
    private String state = "idle", startFocus = "", lastFocus = "", typed = "";
    private long deadline, stageDeadline;
    private int steps, unchanged, done, maximum;
    private boolean applying;
    private ChannelDocument requested;
    private MovePlan plan;
    private MovePlan.Move move;

    public static TvAccessibilityService active() { return instance; }
    public boolean busy() { return !state.equals("idle"); }
    @Override protected void onServiceConnected() { instance = this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { /* Yalnız başlatılmış iş zamanlayıcısı işlem yapar. */ }
    @Override public void onInterrupt() { stop(); }
    @Override public void onDestroy() { stop(); if (instance == this) instance = null; super.onDestroy(); }
    @Override public boolean onUnbind(Intent intent) { stop(); instance = null; return super.onUnbind(intent); }

    public void startRead() { begin(null, 0); }
    public void startApply(ChannelDocument document, int maxMoves) {
        if (!BuildConfig.TV_WRITE_ENABLED) throw new IllegalStateException(getString(R.string.write_disabled));
        if (document == null) throw new IllegalArgumentException(getString(R.string.import_first));
        try {
            String version = getPackageManager().getPackageInfo(TvScreen.PACKAGE, 0).versionName;
            if (!"3.3.143.2".equals(version)) throw new IllegalStateException(getString(R.string.unsupported_write_version));
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            throw new IllegalStateException(getString(R.string.adapter_unavailable));
        }
        new MovePlan(document); // Bilinmeyen/yinelenen numaralarda hiçbir ekran işlemi başlatma.
        begin(document, maxMoves);
    }

    private void begin(ChannelDocument document, int maxMoves) {
        if (Build.VERSION.SDK_INT < 33) throw new IllegalStateException(getString(R.string.android_13_required));
        if (busy()) throw new IllegalStateException(getString(R.string.operation_busy));
        applying = document != null; requested = document; maximum = maxMoves;
        done = 0; steps = 0; unchanged = 0; startFocus = ""; lastFocus = "";
        scanned.clear(); state = "waiting";
        deadline = SystemClock.elapsedRealtime() + 120_000;
        new DocumentStore(this).operation("waiting", getString(R.string.waiting_screen));
        handler.postDelayed(step, 1000);
    }

    public void stop() {
        if (!busy()) return;
        handler.removeCallbacks(step);
        state = "idle";
        // Taşıma/diyalog açık olabilir: bilinmeyen ekrana körlemesine tuş gönderme.
        new DocumentStore(this).operation("stopped", getString(R.string.stopped_check_tv));
    }

    private void fail(String message) {
        handler.removeCallbacks(step); state = "idle";
        String detail = message + " " + getString(R.string.check_before_retry);
        new DocumentStore(this).operation("error", detail);
        Toast.makeText(this, detail, Toast.LENGTH_LONG).show();
    }

    private void later(long delay) { handler.postDelayed(step, delay); }
    private void transition(String value) { state = value; stageDeadline = SystemClock.elapsedRealtime() + 8000; later(650); }

    @TargetApi(33)
    private void tick() {
        if (!busy()) return;
        try {
            long now = SystemClock.elapsedRealtime();
            if (now > deadline) { fail(getString(R.string.operation_timeout)); return; }
            AccessibilityNodeInfo root = getRootInActiveWindow();
            TvScreen screen = TvScreen.read(root);
            if (state.equals("waiting")) {
                if (!screen.supported || !screen.rearrange) { later(700); return; }
                requireIdle(screen);
                state = "scan"; deadline = now + 20 * 60_000;
            } else if (!screen.supported) { fail(getString(R.string.screen_left)); return; }

            switch (state) {
                case "scan": scan(screen); break;
                case "navigate": navigate(screen); break;
                case "held":
                    if (!screen.rearrange || !screen.moving) { retryStage(); break; }
                    TvScreen.Row held = null;
                    for (TvScreen.Row row : screen.rows) if (row.held) held = row;
                    if (held == null || !held.key().equals(key(move.channel))) throw new IllegalStateException(getString(R.string.wrong_channel));
                    action(GLOBAL_ACTION_DPAD_RIGHT); transition("button"); break;
                case "button":
                    if (!screen.rearrange || !screen.moving || !screen.floatFocused) { retryStage(); break; }
                    action(GLOBAL_ACTION_DPAD_CENTER); transition("dialog"); break;
                case "dialog":
                    if (!screen.dialog) { retryStage(); break; }
                    // Bu adaptör boş giriş bekler; farklı sürümde değer silmeye çalışılmaz.
                    if (!screen.dialogValue.isEmpty()) throw new IllegalStateException(getString(R.string.dialog_mismatch));
                    typed = ""; transition("digit"); break;
                case "digit":
                    if (!screen.dialog || !screen.dialogValue.equals(typed)) throw new IllegalStateException(getString(R.string.dialog_mismatch));
                    String digits = String.valueOf(move.number);
                    if (typed.length() < digits.length()) {
                        char digit = digits.charAt(typed.length());
                        click(root, "input_number_view_" + digit); typed += digit; transition("digit");
                    } else {
                        // Kesin hedef değeri doğrulandıktan sonra yalnızca onay düğmesine basılır.
                        new DocumentStore(this).operation("committing", getString(R.string.verifying_move));
                        click(root, "input_number_view_action_right"); transition("verify");
                    }
                    break;
                case "verify":
                    List<Channel> expected = plan.expected(move);
                    if (screen.rearrange && !screen.moving && matches(screen.rows, expected)
                        && screen.rows.stream().anyMatch(row -> row.number == move.number && row.name.equals(move.channel.name))) {
                        plan.commit(move); done++;
                        persistProgress();
                        if (maximum > 0 && done >= maximum) { complete(); break; }
                        move = plan.next();
                        if (move == null) complete(); else transition("navigate");
                    } else retryStage();
                    break;
                default: break;
            }
        } catch (Exception e) { fail(e.getMessage() == null ? getString(R.string.operation_failed) : e.getMessage()); }
    }

    private void retryStage() {
        if (SystemClock.elapsedRealtime() > stageDeadline) throw new IllegalStateException(getString(R.string.verification_failed));
        later(650);
    }

    @TargetApi(33)
    private void scan(TvScreen screen) throws Exception {
        requireIdle(screen);
        TvScreen.Row focused = screen.focus();
        if (focused == null) throw new IllegalStateException(getString(R.string.no_focus));
        HashSet<String> visible = new HashSet<>();
        for (TvScreen.Row row : screen.rows) {
            if (!visible.add(row.key())) throw new IllegalStateException(getString(R.string.ambiguous_channels));
            scanned.put(row.key(), row);
        }
        if (startFocus.isEmpty()) startFocus = focused.key();
        else if (steps > 1 && focused.key().equals(startFocus) && !lastFocus.equals(startFocus)) {
            finishScan(); return;
        }
        unchanged = focused.key().equals(lastFocus) ? unchanged + 1 : 0;
        if (unchanged >= 3 || steps >= 10000) throw new IllegalStateException(getString(R.string.incomplete_scan));
        lastFocus = focused.key(); steps++;
        action(GLOBAL_ACTION_DPAD_DOWN); later(650);
    }

    private void finishScan() throws Exception {
        ArrayList<TvScreen.Row> rows = new ArrayList<>(scanned.values());
        rows.sort(Comparator.comparingInt(row -> row.number));
        if (applying) {
            List<Channel> baseline = requested.baseline();
            if (rows.size() != baseline.size()) throw new IllegalStateException(getString(R.string.list_mismatch));
            for (int i = 0; i < rows.size(); i++) if (!rows.get(i).key().equals(key(baseline.get(i))))
                throw new IllegalStateException(getString(R.string.list_mismatch));
            plan = new MovePlan(requested); move = plan.next();
            new DocumentStore(this).save(requested, true);
            if (move == null) complete(); else transition("navigate");
        } else {
            ArrayList<Channel> channels = new ArrayList<>();
            for (TvScreen.Row row : rows) channels.add(new Channel(channels.size() + 1L, row.name, row.number, row.scrambled));
            ChannelDocument doc = new ChannelDocument(Build.MANUFACTURER + " " + Build.MODEL, "screen:com.mitv.livetv", Instant.now().toString(), channels);
            new DocumentStore(this).save(doc, true); complete();
        }
    }

    @TargetApi(33)
    private void navigate(TvScreen screen) {
        requireIdle(screen);
        List<Channel> current = plan.current();
        if (!matches(screen.rows, current)) throw new IllegalStateException(getString(R.string.list_mismatch));
        TvScreen.Row focused = screen.focus();
        if (focused == null) throw new IllegalStateException(getString(R.string.no_focus));
        int at = -1;
        for (int i = 0; i < current.size(); i++) if (key(current.get(i)).equals(focused.key())) at = i;
        if (at < 0) throw new IllegalStateException(getString(R.string.list_mismatch));
        if (at == move.from) {
            action(GLOBAL_ACTION_DPAD_CENTER); transition("held");
        } else {
            if (SystemClock.elapsedRealtime() > stageDeadline + current.size() * 1000L) throw new IllegalStateException(getString(R.string.no_focus));
            int down = (move.from - at + current.size()) % current.size();
            int up = (at - move.from + current.size()) % current.size();
            action(down <= up ? GLOBAL_ACTION_DPAD_DOWN : GLOBAL_ACTION_DPAD_UP); later(500);
        }
    }

    private static String key(Channel c) { return c.number + "|" + c.name; }
    private static boolean matches(List<TvScreen.Row> rows, List<Channel> channels) {
        if (rows.isEmpty()) return false;
        HashMap<Integer, String> byNumber = new HashMap<>();
        for (Channel c : channels) byNumber.put(c.number, c.name);
        for (TvScreen.Row row : rows) if (!row.name.equals(byNumber.get(row.number))) return false;
        return true;
    }
    private void requireIdle(TvScreen screen) {
        if (!screen.rearrange || screen.moving || screen.dialog) throw new IllegalStateException(getString(R.string.expected_idle_screen));
    }
    private void action(int action) {
        if (!performGlobalAction(action)) throw new IllegalStateException(getString(R.string.action_unavailable));
    }
    private void click(AccessibilityNodeInfo root, String id) {
        AccessibilityNodeInfo node = TvScreen.find(root, id);
        if (node == null || !node.isEnabled() || !node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            throw new IllegalStateException(getString(R.string.action_unavailable));
    }
    private void persistProgress() throws Exception {
        HashMap<Long, Channel> updated = new HashMap<>();
        for (Channel c : plan.current()) updated.put(c.id, c);
        ArrayList<Channel> desired = new ArrayList<>();
        for (Channel c : requested.channels) desired.add(updated.get(c.id));
        requested = requested.reordered(desired);
        new DocumentStore(this).save(requested, false);
        new DocumentStore(this).operation("verified", getString(R.string.moves_completed, done));
    }
    private void complete() {
        state = "idle"; handler.removeCallbacks(step);
        String message = applying ? getString(R.string.moves_completed, done) : getString(R.string.scan_completed, scanned.size());
        new DocumentStore(this).operation("done", message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
