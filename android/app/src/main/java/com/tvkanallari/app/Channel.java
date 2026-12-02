package com.tvkanallari.app;

public final class Channel {
    public final long id;
    public final String name;
    public final Integer number;
    public final Boolean scrambled;

    public Channel(long id, String name, Integer number, Boolean scrambled) {
        if (id < 0 || name == null || name.trim().isEmpty() || name.length() > 500)
            throw new IllegalArgumentException("Invalid channel");
        if (number != null && (number < 0 || number > 99999))
            throw new IllegalArgumentException("Invalid channel number");
        this.id = id;
        this.name = name.trim();
        this.number = number;
        this.scrambled = scrambled;
    }

    public Channel withNumber(Integer value) { return new Channel(id, name, value, scrambled); }
}
