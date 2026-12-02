package com.tvkanallari.app;

import java.text.Collator;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class ChannelEditor {
    private ChannelDocument document;
    private final ArrayDeque<ChannelDocument> past = new ArrayDeque<>(), future = new ArrayDeque<>();
    public ChannelDocument document() { return document; }
    public void load(ChannelDocument value) { document = value; past.clear(); future.clear(); }
    public boolean canUndo() { return !past.isEmpty(); }
    public boolean canRedo() { return !future.isEmpty(); }
    private void commit(List<Channel> next) {
        if (document.channels.equals(next)) return;
        past.addLast(document);
        if (past.size() > 50) past.removeFirst();
        future.clear();
        document = document.reordered(next);
    }
    public void move(int from, int to) {
        if (document == null || from < 0 || from >= document.channels.size() || to < 0 || to >= document.channels.size()) throw new IllegalArgumentException("Invalid move");
        ArrayList<Channel> next = new ArrayList<>(document.channels);
        next.add(to, next.remove(from)); commit(next);
    }
    public void sort(boolean hdFirst, Locale locale) {
        ArrayList<Channel> next = new ArrayList<>(document.channels);
        Collator collator = Collator.getInstance(locale);
        collator.setStrength(Collator.PRIMARY);
        Comparator<Channel> comparator = hdFirst ? Comparator.comparingInt(c -> isHd(c.name) ? 0 : 1) : (a, b) -> collator.compare(a.name, b.name);
        next.sort(comparator); commit(next);
    }
    public void reset() { commit(document.baseline()); }
    public void undo() { if (canUndo()) { future.addLast(document); document = past.removeLast(); } }
    public void redo() { if (canRedo()) { past.addLast(document); document = future.removeLast(); } }
    public static boolean isHd(String name) { return name.toUpperCase(Locale.ROOT).matches(".*(?:^|[^A-Z])(HD|UHD|FHD|4K)(?:[^A-Z]|$).*"); }
}
