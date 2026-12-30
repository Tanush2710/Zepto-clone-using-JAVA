package com.example.zepto;

import android.os.Bundle;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.*;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import static android.view.ViewGroup.LayoutParams.*;
import static com.example.zepto.Ui.*;

public class MainActivity extends AppCompatActivity implements Store.Observer {
    Store store;
    Ui ui;
    private BottomNavigationView nav;
    private FrameLayout content;
    private LinearLayout actions;
    private ProductPage shop;
    private Account account;
    private int tab = R.id.shop;
    String detail, query = "", category = "All";
    boolean checkout;
    private int shopScroll;
    private boolean switching;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        store = (Store) getApplication();
        ui = new Ui(this);
        account = new Account(this);
        nav = findViewById(R.id.bottom_navigation);
        nav.setSaveEnabled(false);
        content = findViewById(R.id.content);
        actions = findViewById(R.id.actions);
        if (state != null) {
            account.preview = state.getBoolean("preview", true);
            tab = state.getInt("tab", R.id.shop);
            query = state.getString("query", "");
            category = state.getString("category", "All");
            detail = state.getString("detail");
            checkout = state.getBoolean("review");
            shopScroll = state.getInt("scroll");
        }
        nav.setSelectedItemId(tab);
        nav.setOnItemSelectedListener(item -> {
            if (!switching) go(item.getItemId());
            return true;
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (checkout || detail != null) go(tab);
                else if (tab != R.id.shop) go(R.id.shop);
                else finish();
            }
        });
        content.addView(new ProgressBar(this), new FrameLayout.LayoutParams(ui.dp(48), ui.dp(48), Gravity.CENTER));
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("preview", account.preview);
        out.putInt("tab", tab);
        out.putString("query", query);
        out.putString("category", category);
        out.putString("detail", detail);
        out.putBoolean("review", checkout);
        out.putInt("scroll", shop == null ? shopScroll : shop.position());
    }

    @Override protected void onStart() { super.onStart(); store.attach(this); }
    @Override protected void onStop() { store.detach(this); super.onStop(); }

    void go(int target) {
        if (store.data == null) return;
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(content.getWindowToken(), 0);
        tab = target;
        detail = null;
        checkout = false;
        switching = true;
        if (nav.getSelectedItemId() != tab) nav.setSelectedItemId(tab);
        switching = false;
        show();
    }

    void show() {
        if (shop != null) shopScroll = shop.position();
        shop = null;
        content.removeAllViews();
        actions.removeAllViews();
        ui.pad(actions, 0, 0);
        updateBadge();
        if (tab == R.id.shop && detail == null) {
            shop = new ProductPage(this);
            content.addView(shop.build(shopScroll));
            return;
        }
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = ui.column();
        ui.pad(page, 16, 16);
        scroll.addView(page, MATCH_PARENT, WRAP_CONTENT);
        content.addView(scroll);
        LinearLayout header = ui.row();
        if (detail != null || checkout) {
            ImageView back = ui.icon(R.drawable.baseline_arrow_back_24, INK);
            back.setContentDescription("Back");
            back.setOnClickListener(v -> go(tab));
            ui.pad(back, 10, 10);
            header.addView(back, ui.dp(48), ui.dp(48));
        }
        String title = detail != null ? "Product details" : checkout ? "Checkout" :
                tab == R.id.cart ? "Your cart" : tab == R.id.orders ? "My Orders" : "Settings";
        ui.flex(header, ui.title(title, 25));
        ui.add(page, header, 4);
        if (detail != null) ProductPage.details(this, page);
        else if (tab == R.id.cart) new Basket(this).render(page);
        else if (tab == R.id.orders) new Receipts(this).render(page);
        else account.render(page);
    }

    @Override public void refresh() {
        if (store.loadFailed) {
            content.removeAllViews();
            content.addView(ui.body("Your saved data could not be read. Free up storage and reopen Zest."));
            return;
        }
        if (tab == R.id.shop && shop != null) shop.refresh();
        else {
            int y = content.getChildAt(0) instanceof ScrollView ? content.getChildAt(0).getScrollY() : 0;
            show();
            if (content.getChildAt(0) instanceof ScrollView scroll) scroll.post(() -> scroll.scrollTo(0, y));
        }
    }

    void change(Product p, int delta, Runnable updated) {
        if (!store.data.change(p, delta)) {
            message(store.data.pending != null ? "Finish your pending order in Cart." : "Limit of 20 per product.");
            return;
        }
        store.save();
        updateBadge();
        updated.run();
    }

    void updateBadge() {
        int count = store.data.count();
        if (count == 0) nav.removeBadge(R.id.cart);
        else nav.getOrCreateBadge(R.id.cart).setNumber(count);
    }

    void action(View view) {
        actions.removeAllViews();
        ui.pad(actions, 16, 8);
        ui.add(actions, view, 0);
    }

    void editAddress(Address old) { account.edit(old); }
    @Override public void placed() { go(R.id.orders); message(Store.DEMO ? "Demo order placed" : "Order confirmed"); }
    @Override public void message(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }
}
