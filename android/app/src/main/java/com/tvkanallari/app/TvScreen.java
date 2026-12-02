package com.tvkanallari.app;

import android.view.accessibility.AccessibilityNodeInfo;
import android.graphics.Rect;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Ekran kimlikleri yalnızca bu adaptöre aittir; başka paketlerde asla kullanılmaz. */
final class TvScreen {
    static final String PACKAGE = "com.mitv.livetv";
    final ArrayList<Row> rows = new ArrayList<>();
    boolean supported, rearrange, moving, dialog, floatFocused;
    String dialogValue = "";

    static final class Row {
        final int number, top;
        final String name;
        final boolean focused, held, scrambled;
        Row(int number, String name, boolean focused, boolean held, boolean scrambled, int top) {
            this.number = number; this.name = name; this.focused = focused; this.held = held; this.scrambled = scrambled; this.top = top;
        }
        String key() { return number + "|" + name; }
    }

    static AccessibilityNodeInfo find(AccessibilityNodeInfo root, String id) {
        if (root == null) return null;
        List<AccessibilityNodeInfo> found = root.findAccessibilityNodeInfosByViewId(PACKAGE + ":id/" + id);
        return found.isEmpty() ? null : found.get(0);
    }

    static String text(AccessibilityNodeInfo node) { return node == null || node.getText() == null ? "" : node.getText().toString().trim(); }

    static TvScreen read(AccessibilityNodeInfo root) {
        TvScreen screen = new TvScreen();
        if (root == null || root.getPackageName() == null || !PACKAGE.contentEquals(root.getPackageName())) return screen;
        screen.supported = true;
        screen.rearrange = find(root, "list_move_channel") != null;
        screen.dialog = find(root, "input_number_view_action_right") != null;
        AccessibilityNodeInfo floating = find(root, "float_view_move_frame");
        screen.moving = floating != null;
        screen.floatFocused = floating != null && floating.isFocused();
        screen.dialogValue = text(find(root, "input_number_view_input"));
        List<AccessibilityNodeInfo> frames = root.findAccessibilityNodeInfosByViewId(PACKAGE + ":id/list_item_channel_move_frame");
        for (AccessibilityNodeInfo frame : frames) {
            String number = text(find(frame, "common_channel_info_number"));
            String name = text(find(frame, "common_channel_info_channel_name"));
            if (!number.matches("[0-9]{1,5}") || name.isEmpty()) continue;
            Rect bounds = new Rect(); frame.getBoundsInScreen(bounds);
            boolean held = find(frame, "icon_channel_move") != null;
            screen.moving |= held;
            screen.rows.add(new Row(Integer.parseInt(number), name, focused(frame), held,
                find(frame, "common_channel_info_scrambled") != null, bounds.top));
        }
        screen.rows.sort(Comparator.comparingInt(row -> row.top));
        return screen;
    }

    private static boolean focused(AccessibilityNodeInfo root) {
        ArrayDeque<AccessibilityNodeInfo> pending = new ArrayDeque<>(); pending.add(root);
        int visited = 0;
        while (!pending.isEmpty() && visited++ < 200) {
            AccessibilityNodeInfo node = pending.removeFirst();
            if (node.isFocused() || node.isSelected()) return true;
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null) pending.addLast(child);
            }
        }
        return false;
    }

    Row focus() { for (Row row : rows) if (row.focused) return row; return null; }
}
