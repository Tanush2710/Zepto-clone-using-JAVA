package com.example.zepto;

import com.google.gson.Gson;
import org.junit.Test;
import static org.junit.Assert.*;

public class StoreTest {
    private final CartManager cart = new CartManager();

    private Product add(String id, int price) {
        Product p = new Product();
        p.id = id;
        p.price = price;
        p.mrp = price + 5;
        cart.catalog.add(p);
        cart.change(p, 1);
        return p;
    }

    static Address address() {
        Address a = new Address();
        a.recipient = "Demo Shopper";
        a.street = "12 Market Road";
        a.city = "Pune";
        a.phone = "9000000000";
        a.pin = "411001";
        return a;
    }

    @Test public void deletingLastItemGuardsCheckout() {
        Product p = add("milk", 28);
        cart.change(p, 1);
        assertEquals(56, cart.total(false));
        assertEquals(66, cart.total(true));
        cart.change(p, -2);
        assertEquals(0, cart.count());
        assertEquals(0, cart.total(false));
        assertEquals(CartManager.EMPTY, assertThrows(IllegalStateException.class, cart::beginCheckout).getMessage());
    }

    @Test public void validatesAddressAndRequiresItAtCheckout() {
        add("milk", 28);
        assertThrows(IllegalStateException.class, cart::beginCheckout);
        Address a = address();
        a.pin = "000000";
        assertThrows(IllegalArgumentException.class, () -> cart.saveAddress(a));
        a.pin = "411001";
        a.phone = "123";
        assertNotNull(a.problem());
    }

    @Test public void retryAfterRestartUsesSameIdAndOnlyClearsOnce() {
        Product p = add("milk", 28);
        cart.saveAddress(address());
        Order order = cart.beginCheckout();
        assertFalse(cart.change(p, 1));
        Gson gson = new Gson();
        CartManager restart = gson.fromJson(gson.toJson(cart), CartManager.class);
        assertEquals(cart.deviceKey, restart.deviceKey);
        assertEquals(order.id, restart.beginCheckout().id);
        assertEquals(28, restart.total(false));
        restart.confirm(order);
        assertEquals(0, restart.count());
        restart.change(p, 1);
        restart.confirm(order);
        assertEquals(1, restart.count());
        assertEquals(1, restart.orders.size());
    }

    @Test public void receiptKeepsOriginalAddressAndIndividualStages() {
        add("milk", 28);
        add("bread", 45);
        Address a = address();
        cart.saveAddress(a);
        Order order = cart.beginCheckout();
        cart.confirm(order);
        Address replacement = address();
        replacement.id = a.id;
        replacement.street = "45 New Road";
        cart.saveAddress(replacement);
        assertEquals(1, cart.addresses.size());
        assertEquals("12 Market Road", order.address.street);
        assertTrue(order.advanceDemo(order.created + 21000));
        assertEquals(1, order.lines.get(0).stage);
        assertEquals(0, order.lines.get(1).stage);
        assertTrue(order.advanceDemo(order.created + 90000));
        assertEquals(3, order.lines.get(1).stage);
        assertFalse(order.advanceDemo(order.created));
    }
}
