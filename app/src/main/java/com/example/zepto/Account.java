package com.example.zepto;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.*;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.NotificationManagerCompat;
import com.google.android.material.textfield.TextInputLayout;
import static com.example.zepto.Ui.*;

final class Account {
    private final MainActivity app;
    private final Ui ui;
    boolean preview = true;
    private final ActivityResultLauncher<String> permission;

    Account(MainActivity app) {
        this.app = app;
        ui = app.ui;
        permission = app.registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            if (granted) enable();
            else app.message("Notifications are off. You can allow them in Android settings.");
        });
    }

    void render(LinearLayout page) {
        CartManager data = app.store.data;
        ui.add(page, ui.text("Delivery addresses", 19, INK, true), 22);
        if (data.addresses.isEmpty()) ui.add(page, ui.body("Save an address for faster checkout."), 8);
        for (Address a : data.addresses) {
            LinearLayout card = ui.card(page);
            boolean selected = a == data.selected();
            ui.add(card, ui.text(a.label + (selected ? "    ·    Selected" : ""), 17, selected ? GREEN : INK, true), 0);
            ui.add(card, ui.body(a.summary()), 8);
            LinearLayout row = ui.row();
            ui.flex(row, ui.button("Edit", false, () -> edit(a)));
            row.addView(new Space(app), ui.dp(8), 1);
            ui.flex(row, ui.button("Delete", false, () -> new AlertDialog.Builder(app)
                    .setTitle("Delete " + a.label + "?").setMessage("Existing orders keep their original delivery details.")
                    .setNegativeButton("Cancel", null).setPositiveButton("Delete", (dialog, which) -> {
                        data.addresses.remove(a);
                        changed();
                    }).show()));
            ui.add(card, row, 12);
            if (!selected) ui.add(card, ui.button("Use this address", false, () -> {
                data.saveAddress(a);
                changed();
            }), 8);
        }
        ui.add(page, ui.button("+  Add address", true, () -> edit(null)), 14);
        LinearLayout panel = ui.card(page);
        ui.add(panel, ui.text("Offers & notifications", 18, INK, true), 0);
        if (Offers.available(app)) {
            boolean subscribed = Offers.enabled(app);
            ui.add(panel, ui.body("Get occasional grocery deals on this device."), 8);
            ui.add(panel, ui.button(subscribed ? "Turn off offers" : "Enable offers", false, () -> {
                if (subscribed) Offers.subscribe(app, false);
                else request(false);
            }), 12);
        } else {
            ui.add(panel, ui.body("This build supports local tests. Connect Firebase to receive promotional pushes."), 8);
        }
        ui.add(panel, ui.button("Test notification", false, () -> request(true)), 10);
        ui.add(page, ui.body("Zest 2.0   ·   " + (Store.DEMO ? "Demo store" : "Connected store build")), 22);
    }

    private void request(boolean local) {
        preview = local;
        if (Build.VERSION.SDK_INT >= 33 && app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) permission.launch(Manifest.permission.POST_NOTIFICATIONS);
        else enable();
    }

    private void enable() {
        if (!NotificationManagerCompat.from(app).areNotificationsEnabled()) {
            app.message("Allow notifications in Android settings first.");
        } else if (preview) Offers.post(app, "Zest · Test notification", "Your grocery alerts are ready.");
        else Offers.subscribe(app, true);
    }

    private void changed() {
        app.store.save();
        app.refresh();
    }

    void edit(Address old) {
        Address value = old == null ? new Address() : old;
        ScrollView scroll = new ScrollView(app);
        LinearLayout form = ui.column();
        ui.pad(form, 20, 6);
        scroll.addView(form);
        EditText label = field(form, "Label (Home, Work…)", value.label, 24, false);
        EditText name = field(form, "Recipient", value.recipient, 64, false);
        EditText phone = field(form, "Mobile number", value.phone, 10, true);
        EditText street = field(form, "Flat, street and area", value.street, 160, false);
        EditText city = field(form, "City", value.city, 60, false);
        EditText pin = field(form, "PIN code", value.pin, 6, true);
        TextView error = ui.text("", 14, 0xffad2038, true);
        ui.add(form, error, 6);
        AlertDialog dialog = new AlertDialog.Builder(app).setTitle(old == null ? "Add address" : "Edit address")
                .setView(scroll).setNegativeButton("Cancel", null).setPositiveButton("Save", null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Address address = new Address();
            address.id = value.id;
            address.label = label.getText().toString().trim();
            address.recipient = name.getText().toString().trim();
            address.phone = phone.getText().toString().trim();
            address.street = street.getText().toString().trim();
            address.city = city.getText().toString().trim();
            address.pin = pin.getText().toString().trim();
            if (address.problem() != null) {
                error.setText(address.problem());
                scroll.post(() -> scroll.fullScroll(android.view.View.FOCUS_DOWN));
                return;
            }
            app.store.data.saveAddress(address);
            dialog.dismiss();
            changed();
        });
    }

    private EditText field(LinearLayout form, String hint, String initial, int max, boolean numeric) {
        TextInputLayout container = new TextInputLayout(app);
        container.setHint(hint);
        EditText field = new com.google.android.material.textfield.TextInputEditText(app);
        field.setInputType(numeric ? InputType.TYPE_CLASS_NUMBER :
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        field.setText(initial);
        container.addView(field);
        ui.add(form, container, 8);
        return field;
    }
}
