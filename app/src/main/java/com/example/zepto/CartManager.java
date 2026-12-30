package com.example.zepto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Persisted customer data. Products and addresses are replaced on edit so receipts retain snapshots. */
final class CartManager {
    static final String EMPTY = "Your cart is empty. Add products to continue.";
    final String deviceKey = UUID.randomUUID().toString();
    List<Product> catalog = new ArrayList<>();
    final Map<String, Integer> quantities = new LinkedHashMap<>();
    final List<Address> addresses = new ArrayList<>();
    List<Order> orders = new ArrayList<>();
    Order pending;

    Address selected() {
        return addresses.isEmpty() ? null : addresses.get(0);
    }

    void saveAddress(Address address) {
        if (address.problem() != null) throw new IllegalArgumentException(address.problem());
        addresses.removeIf(old -> old.id.equals(address.id));
        addresses.add(0, address);
    }

    int quantity(Product p) {
        Integer value = quantities.get(p.id);
        return value == null ? 0 : value;
    }

    boolean change(Product p, int delta) {
        int next = quantity(p) + delta;
        if (pending != null || next < 0 || next > 20) return false;
        if (next == 0) quantities.remove(p.id);
        else quantities.put(p.id, next);
        return true;
    }

    int count() {
        int units = 0;
        for (int quantity : quantities.values()) units += quantity;
        return units;
    }

    int total(boolean fullPrice) {
        int amount = 0;
        for (Product p : catalog) amount += (fullPrice ? p.mrp : p.price) * quantity(p);
        return amount;
    }

    Order beginCheckout() {
        if (pending != null) return pending;
        if (count() == 0) throw new IllegalStateException(EMPTY);
        if (selected() == null) throw new IllegalStateException("Add a delivery address first.");
        Order order = new Order();
        order.address = selected();
        order.total = total(false);
        for (Product p : catalog) {
            if (quantity(p) > 0) order.lines.add(new Order.Line(p, quantity(p)));
        }
        if (order.lines.size() != quantities.size()) throw new IllegalStateException("Review unavailable products.");
        pending = order;
        return order;
    }

    void confirm(Order order) {
        if (pending == null || !pending.id.equals(order.id)) return;
        orders.removeIf(old -> old.id.equals(order.id));
        orders.add(0, order);
        quantities.clear();
        pending = null;
    }
}
