package com.tvkanallari.app;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Kullanıcının seçtiği sıralamadan deterministik taşıma adımları üretir. */
public final class MovePlan {
    public static final class Move {
        public final int from, to, number;
        public final Channel channel;
        Move(int from, int to, int number, Channel channel) { this.from = from; this.to = to; this.number = number; this.channel = channel; }
    }
    private final ArrayList<Channel> current;
    private final List<Channel> desired;
    private final ArrayList<Integer> numbers = new ArrayList<>();

    public MovePlan(ChannelDocument document) {
        current = new ArrayList<>(document.baseline()); desired = document.channels;
        HashSet<Integer> seen = new HashSet<>();
        for (Channel channel : current) {
            if (channel.number == null || !seen.add(channel.number)) throw new IllegalArgumentException("TV write requires unique known channel numbers");
            numbers.add(channel.number);
        }
    }
    public List<Channel> current() { return new ArrayList<>(current); }
    public Move next() {
        for (int to = 0; to < desired.size(); to++) {
            if (current.get(to).id == desired.get(to).id) continue;
            for (int from = to + 1; from < current.size(); from++) if (current.get(from).id == desired.get(to).id)
                return new Move(from, to, numbers.get(to), current.get(from));
            throw new IllegalStateException("Mismatched order");
        }
        return null;
    }
    public List<Channel> expected(Move move) {
        ArrayList<Channel> result = new ArrayList<>(current);
        result.add(move.to, result.remove(move.from));
        for (int i = 0; i < result.size(); i++) result.set(i, result.get(i).withNumber(numbers.get(i)));
        return result;
    }
    public void commit(Move move) {
        if (current.get(move.from).id != move.channel.id) throw new IllegalStateException("Stale move");
        List<Channel> expected = expected(move); current.clear(); current.addAll(expected);
    }
}
