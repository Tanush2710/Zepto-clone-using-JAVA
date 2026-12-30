package com.example.zepto;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class Order {
    static final String[] STAGES = {"Confirmed", "Packed", "Out for delivery", "Delivered"};

    static class Line {
        Product product;
        int quantity, stage;

        Line(Product product, int quantity) {
            this.product = product;
            this.quantity = quantity;
        }
    }

    String id = UUID.randomUUID().toString();
    long created = System.currentTimeMillis();
    List<Line> lines = new ArrayList<>();
    Address address;
    int total;

    String number() {
        return "#" + id.substring(0, 8).toUpperCase(java.util.Locale.ROOT);
    }

    // The demo deliberately staggers different items. Live orders only use server stages.
    boolean advanceDemo(long now) {
        boolean changed = false;
        int delay = 0;
        for (Line line : lines) {
            int stage = (int) Math.min(3, (now - created - delay) / 20000L);
            if (stage > line.stage) {
                line.stage = stage;
                changed = true;
            }
            delay = Math.min(15000, delay + 5000);
        }
        return changed;
    }
}
