package com.example.zepto;

import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import static com.example.zepto.Ui.*;

final class Basket {
    private final MainActivity app;
    private final Ui ui;
    private final CartManager data;

    Basket(MainActivity app) {
        this.app = app;
        ui = app.ui;
        data = app.store.data;
    }

    void render(LinearLayout page) {
        if (data.count() == 0) {
            LinearLayout empty = ui.card(page);
            empty.addView(ui.icon(R.drawable.bag, PURPLE), ui.dp(56), ui.dp(56));
            ui.add(empty, ui.text(CartManager.EMPTY, 18, INK, true), 20);
            ui.add(empty, ui.button("Browse groceries", true, () -> app.go(R.id.shop)), 18);
            return;
        }
        if (data.pending != null) {
            ui.add(page, ui.body("Waiting for confirmation. Retrying uses the same order number."), 14);
            for (Order.Line line : data.pending.lines) item(page, line.product, line.quantity, false);
            ui.add(page, ui.body(data.pending.address.summary()), 12);
            placeButton("Retry order", data.pending.total);
            return;
        }

        if (app.checkout) {
            LinearLayout address = ui.card(page);
            Address selected = data.selected();
            ui.add(address, ui.text("Deliver to" + (selected == null ? "" : " " + selected.label), 18, INK, true), 0);
            if (selected != null) {
                ui.add(address, ui.body(selected.summary()), 8);
                ui.add(address, ui.button("Change address", false, this::choose), 14);
            } else {
                ui.add(address, ui.button("Add delivery address", true, () -> app.editAddress(null)), 14);
            }
            ui.add(page, ui.text("Cash on delivery", 16, INK, true), 20);
            ui.add(page, ui.body(Store.DEMO ? "Demo only. No payment or delivery will take place."
                    : "Pay your delivery partner when the order arrives."), 5);
        }

        for (Product p : data.catalog) {
            if (data.quantity(p) > 0) item(page, p, data.quantity(p), !app.checkout);
        }
        LinearLayout bill = ui.card(page);
        int total = data.total(false);
        int full = data.total(true);
        cost(bill, "Items at MRP", "₹" + full, MUTED);
        cost(bill, "Your savings", "− ₹" + (full - total), GREEN);
        cost(bill, "Delivery", "Free", GREEN);
        cost(bill, "Total to pay", "₹" + total, INK);

        if (!app.checkout) {
            app.action(ui.button("Checkout   ·   ₹" + total + "   →", true, () -> {
                if (data.count() == 0) {
                    app.message(CartManager.EMPTY);
                    return;
                }
                app.checkout = true;
                app.show();
            }));
        } else if (data.selected() != null) {
            placeButton(Store.DEMO ? "Place demo order" : "Place order", total);
        }
    }

    private void placeButton(String label, int total) {
        boolean offline = !Store.DEMO && !app.store.connected;
        String text = offline ? "Reconnect to place order" : app.store.submitting ? "Confirming…" : label + "   ·   ₹" + total;
        TextView button = ui.button(text, true, app.store::checkout);
        button.setEnabled(!offline && !app.store.submitting);
        if (!button.isEnabled()) button.setAlpha(.65f);
        app.action(button);
    }

    private void item(LinearLayout page, Product p, int quantity, boolean editable) {
        LinearLayout card = ui.card(page);
        LinearLayout row = ui.row();
        row.addView(ui.photo(p), ui.dp(60), ui.dp(60));
        LinearLayout info = ui.column();
        ui.pad(info, 10, 0);
        ui.add(info, ui.text(p.name, 16, INK, true), 0);
        ui.add(info, ui.body(p.unit + "  ·  ₹" + p.price + " × " + quantity), 4);
        ui.flex(row, info);
        row.addView(ui.text("₹" + (p.price * quantity), 16, INK, true));
        ui.add(card, row, 0);
        if (editable) {
            LinearLayout controls = ui.row();
            TextView remove = ui.button("Remove", false, () -> app.change(p, -quantity, app::refresh));
            remove.setContentDescription("Remove " + p.name);
            ui.flex(controls, remove);
            controls.addView(new Space(app), ui.dp(12), 1);
            controls.addView(ui.stepper(p, "", app::refresh), ui.dp(128), ui.dp(48));
            ui.add(card, controls, 12);
        }
    }

    private void cost(LinearLayout card, String label, String amount, int color) {
        LinearLayout row = ui.row();
        ui.flex(row, ui.text(label, 15, color, color == INK));
        row.addView(ui.text(amount, 15, color, true));
        ui.add(card, row, 8);
    }

    private void choose() {
        String[] options = new String[data.addresses.size() + 1];
        for (int i = 0; i < data.addresses.size(); i++) {
            Address address = data.addresses.get(i);
            options[i] = address.label + " · " + address.street + ", " + address.city;
        }
        options[options.length - 1] = "+ Add another address";
        new AlertDialog.Builder(app).setTitle("Choose delivery address").setItems(options, (d, which) -> {
            if (which == data.addresses.size()) app.editAddress(null);
            else {
                data.saveAddress(data.addresses.get(which));
                app.store.save();
                app.refresh();
            }
        }).show();
    }
}
