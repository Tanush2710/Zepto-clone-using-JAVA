package com.example.zepto;

import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import androidx.recyclerview.widget.*;
import java.util.*;
import static com.example.zepto.Ui.*;
import static android.view.ViewGroup.LayoutParams.*;

final class ProductPage {
    private final MainActivity app;
    private final Ui ui;
    private final CartManager data;
    private ProductAdapter adapter;
    private GridLayoutManager layout;
    private LinearLayout filters;
    private TextView location, mode;
    private EditText search;

    ProductPage(MainActivity app) {
        this.app = app;
        ui = app.ui;
        data = app.store.data;
    }

    View build(int position) {
        LinearLayout page = ui.column();
        LinearLayout top = ui.column();
        ui.pad(top, 16, 8);
        LinearLayout header = ui.row();
        TextView logo = ui.title("zest", 34);
        logo.setTextColor(PURPLE);
        logo.setLetterSpacing(-0.075f);
        ui.flex(header, logo);
        mode = ui.text("", 12, PURPLE, true);
        ui.pad(mode, 10, 6);
        header.addView(mode);
        ui.add(top, header, 0);
        location = ui.text("", 14, INK, true);
        location.setSingleLine();
        location.setEllipsize(TextUtils.TruncateAt.END);
        location.setMinHeight(ui.dp(44));
        location.setGravity(Gravity.CENTER_VERTICAL);
        location.setOnClickListener(v -> app.go(R.id.settings));
        android.graphics.drawable.Drawable pin = androidx.core.content.ContextCompat.getDrawable(app, R.drawable.pin).mutate();
        pin.setTint(PURPLE);
        pin.setBounds(0, 0, ui.dp(18), ui.dp(18));
        location.setCompoundDrawables(pin, null, null, null);
        location.setCompoundDrawablePadding(ui.dp(6));
        ui.add(top, location, 0);

        search = new EditText(app);
        search.setSingleLine();
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setHint(R.string.search_hint);
        search.setText(app.query);
        search.setTextSize(15);
        search.setTextColor(INK);
        search.setHintTextColor(MUTED);
        ui.surface(search, WHITE, 16, true);
        ui.pad(search, 14, 12);
        android.graphics.drawable.Drawable lens = androidx.core.content.ContextCompat.getDrawable(app, R.drawable.baseline_search_24).mutate();
        lens.setTint(MUTED);
        search.setCompoundDrawablesWithIntrinsicBounds(lens, null, null, null);
        search.setCompoundDrawablePadding(ui.dp(10));
        ui.add(top, search, 2);
        HorizontalScrollView rail = new HorizontalScrollView(app);
        rail.setHorizontalScrollBarEnabled(false);
        filters = ui.row();
        rail.addView(filters);
        ui.add(top, rail, 12);
        ui.add(page, top, 0);

        RecyclerView list = new RecyclerView(app);
        list.setItemAnimator(null);
        ui.pad(list, 11, 0);
        list.setClipToPadding(false);
        int spans = Math.max(2, app.getResources().getConfiguration().screenWidthDp / 180);
        layout = new GridLayoutManager(app, spans);
        layout.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override public int getSpanSize(int position) { return position == 0 ? spans : 1; }
        });
        list.setLayoutManager(layout);
        adapter = new ProductAdapter(app, () -> {
            app.category = "Fresh";
            search.setText("");
            refresh();
        });
        list.setAdapter(adapter);
        page.addView(list, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable text) {
                app.query = text.toString();
                adapter.filter();
                layout.scrollToPosition(0);
            }
        });
        refresh();
        layout.scrollToPosition(position);
        return page;
    }

    int position() { return Math.max(0, layout.findFirstVisibleItemPosition()); }

    void refresh() {
        boolean online = app.store.connected;
        mode.setText(Store.DEMO ? "Demo store" : online ? "●  Live store" : "Offline · saved items");
        mode.setTextColor(online ? GREEN : PURPLE);
        mode.setBackground(ui.shape(online ? MINT : LIGHT, 20));
        Address a = data.selected();
        location.setText(a == null ? "Set delivery address  ›" : a.label + "  ·  " + a.street + ", " + a.city + "  ›");
        filters.removeAllViews();
        Set<String> categories = new LinkedHashSet<>();
        categories.add("All");
        for (Product p : data.catalog) categories.add(p.category);
        if (!categories.contains(app.category)) app.category = "All";
        for (String name : categories) {
            boolean active = name.equals(app.category);
            TextView chip = ui.button(name, active, () -> {
                app.category = name;
                refresh();
                layout.scrollToPosition(0);
            });
            chip.setMinHeight(ui.dp(40));
            chip.setTextSize(14);
            ui.pad(chip, 16, 9);
            ui.surface(chip, active ? PURPLE : WHITE, 32, !active);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
            lp.rightMargin = ui.dp(8);
            filters.addView(chip, lp);
        }
        adapter.filter();
    }

    static void details(MainActivity app, LinearLayout page) {
        Ui ui = app.ui;
        for (Product p : app.store.data.catalog) {
            if (!p.id.equals(app.detail)) continue;
            LinearLayout panel = ui.card(page);
            panel.addView(ui.photo(p), MATCH_PARENT, ui.dp(226));
            ui.add(page, ui.title(p.name, 24), 20);
            ui.add(page, ui.body(p.unit + "   ·   " + p.category), 6);
            ui.add(page, ui.price(p), 12);
            ui.add(page, ui.text("Save ₹" + (p.mrp - p.price) + " per item", 14, GREEN, true), 6);
            ui.add(page, ui.text("About this product", 17, INK, true), 22);
            ui.add(page, ui.body(p.description), 8);
            LinearLayout actions = ui.row();
            ui.flex(actions, ui.stepper(p, "Add to Cart", app::refresh));
            if (app.store.data.quantity(p) > 0) {
                actions.addView(new Space(app), ui.dp(10), 1);
                ui.flex(actions, ui.button("View cart", false, () -> app.go(R.id.cart)));
            }
            app.action(actions);
            return;
        }
        ui.add(page, ui.body("This product is no longer available."), 16);
    }
}
