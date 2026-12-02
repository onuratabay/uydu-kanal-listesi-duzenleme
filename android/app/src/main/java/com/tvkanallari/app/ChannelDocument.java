package com.tvkanallari.app;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Collections;

public final class ChannelDocument {
    public final String device;
    public final String source;
    public final String readAt;
    public final List<Channel> channels;

    public ChannelDocument(String device, String source, String readAt, List<Channel> channels) {
        if (channels.isEmpty() || channels.size() > 10000) throw new IllegalArgumentException("Invalid channel count (1–10000)");
        HashSet<Long> ids = new HashSet<>();
        for (Channel c : channels) if (!ids.add(c.id)) throw new IllegalArgumentException("Duplicate channel ID: " + c.id);
        this.device = device;
        this.source = source;
        this.readAt = readAt;
        this.channels = Collections.unmodifiableList(new ArrayList<>(channels));
    }

    public ChannelDocument reordered(List<Channel> next) { return new ChannelDocument(device, source, readAt, next); }

    public List<Channel> baseline() {
        ArrayList<Channel> out = new ArrayList<>(channels);
        out.sort((a, b) -> Integer.compare(a.number == null ? Integer.MAX_VALUE : a.number, b.number == null ? Integer.MAX_VALUE : b.number));
        return out;
    }
}
