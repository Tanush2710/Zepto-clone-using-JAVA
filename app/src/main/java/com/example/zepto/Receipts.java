package com.example.zepto;

import android.content.res.ColorStateList;
import android.widget.*;
import java.text.DateFormat;
import java.util.Date;
import static com.example.zepto.Ui.*;

final class Receipts {
    private final MainActivity app;
    private final Ui ui;

    Receipts(MainActivity app) {
        this.app = app;
        ui = app.ui;
    }

    void render(LinearLayout page) {
        CartManager data = app.store.data;
        if (data.pending != null) ui.add(page, ui.button("Check pending order", false, () -> app.go(R.id.cart)), 12);
        if (data.orders.isEmpty()) {
            ui.add(page, ui.body("No orders yet. Your receipts and delivery updates will appear here."), 20);
            ui.add(page, ui.button("Explore groceries", true, () -> app.go(R.id.shop)), 16);
            return;
        }
        ui.add(page, ui.body(Store.DEMO ? "Demo tracking advances every 20 seconds."
                : app.store.connected ? "Live tracking is on." : "Offline · Showing the last saved updates."), 10);
        DateFormat date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        for (Order order : data.orders) {
            LinearLayout card = ui.card(page);
            ui.add(card, ui.text("Order " + order.number(), 18, INK, true), 0);
            ui.add(card, ui.body(date.format(new Date(order.created))), 4);
            for (Order.Line line : order.lines) {
                LinearLayout row = ui.row();
                row.addView(ui.photo(line.product), ui.dp(54), ui.dp(54));
                LinearLayout copy = ui.column();
                ui.pad(copy, 10, 0);
                ui.add(copy, ui.text(line.product.name, 15, INK, true), 0);
                ui.add(copy, ui.body(line.product.unit + " × " + line.quantity + "   ·   ₹"
                        + line.product.price * line.quantity), 4);
                ui.add(copy, ui.text(Order.STAGES[line.stage], 14, GREEN, true), 6);
                ui.flex(row, copy);
                ui.add(card, row, 20);
                ProgressBar progress = new ProgressBar(app, null, android.R.attr.progressBarStyleHorizontal);
                progress.setMax(Order.STAGES.length);
                progress.setProgress(line.stage + 1);
                progress.setProgressTintList(ColorStateList.valueOf(GREEN));
                ui.add(card, progress, 8);
            }
            ui.add(card, ui.text("₹" + order.total + "   ·   Cash on delivery", 16, INK, true), 18);
            ui.add(card, ui.body(order.address.label + "  ·  " + order.address.summary()), 8);
        }
    }
}
