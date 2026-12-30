package com.example.zepto;

import android.graphics.*;
import android.graphics.drawable.*;
import android.content.res.ColorStateList;
import android.widget.*;
import android.view.*;
import androidx.core.content.res.ResourcesCompat;
import static android.view.ViewGroup.LayoutParams.*;

final class Ui {
    static final int INK = 0xff231933, MUTED = 0xff6b6379, PURPLE = 0xff6026c3, LIGHT = 0xfff0eaff,
            GREEN = 0xff006949, MINT = 0xffdbf8e9, BORDER = 0xffebe6f3, WHITE = Color.WHITE;
    final MainActivity app;
    final Typeface heading;

    Ui(MainActivity app) {
        this.app = app;
        heading = ResourcesCompat.getFont(app, R.font.montserrat_black);
    }

    int dp(int value) {
        return Math.round(app.getResources().getDisplayMetrics().density * value);
    }

    GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    void surface(View view, int color, int radius, boolean border) {
        GradientDrawable d = shape(color, radius);
        if (border) d.setStroke(dp(1), BORDER);
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x18512694), d, null));
    }

    void pad(View v, int x, int y) { v.setPadding(dp(x), dp(y), dp(x), dp(y)); }

    LinearLayout column() {
        LinearLayout box = new LinearLayout(app);
        box.setOrientation(LinearLayout.VERTICAL);
        return box;
    }

    LinearLayout row() {
        LinearLayout box = new LinearLayout(app);
        box.setGravity(Gravity.CENTER_VERTICAL);
        return box;
    }

    LinearLayout card(LinearLayout parent) {
        LinearLayout card = column();
        surface(card, WHITE, 20, true);
        pad(card, 16, 16);
        add(parent, card, 12);
        return card;
    }

    void add(LinearLayout parent, View child, int gap) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.topMargin = dp(gap);
        parent.addView(child, params);
    }

    void flex(LinearLayout parent, View view) {
        parent.addView(view, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));
    }

    TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(app);
        v.setText(value);
        v.setTextColor(color);
        v.setTextSize(size);
        v.setIncludeFontPadding(false);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    TextView title(String value, int size) {
        TextView v = text(value, size, INK, true);
        v.setTypeface(heading);
        v.setLetterSpacing(-0.035f);
        return v;
    }

    TextView body(String value) {
        TextView v = text(value, 14, MUTED, false);
        v.setLineSpacing(dp(3), 1);
        return v;
    }

    TextView button(String value, boolean primary, Runnable action) {
        TextView button = text(value, 15, primary ? WHITE : PURPLE, true);
        button.setGravity(Gravity.CENTER);
        surface(button, primary ? PURPLE : LIGHT, 14, false);
        pad(button, 12, 10);
        button.setMinHeight(dp(48));
        button.setFocusable(true);
        button.setOnClickListener(v -> action.run());
        button.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host,
                    android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(Button.class.getName());
            }
        });
        return button;
    }

    ImageView icon(int res, int color) {
        ImageView image = new ImageView(app);
        image.setImageResource(res);
        image.setColorFilter(color);
        return image;
    }

    ImageView photo(Product p) {
        ImageView image = new ImageView(app);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setContentDescription(p.name);
        image.setImageResource(switch (p.id) {
            case "amul_milk" -> R.drawable.amul_milk;
            case "onion" -> R.drawable.onion;
            case "corianderc" -> R.drawable.corianderc;
            case "amul_butter" -> R.drawable.amul_butter;
            case "fortune" -> R.drawable.fortune;
            case "coconut" -> R.drawable.coconut;
            case "ata" -> R.drawable.ata;
            case "bread" -> R.drawable.bread;
            case "maggie" -> R.drawable.maggie;
            case "dryfruit" -> R.drawable.dryfruit;
            case "icecream" -> R.drawable.icecream;
            case "tea" -> R.drawable.tea;
            case "snacks" -> R.drawable.snacks;
            case "fruit" -> R.drawable.fruit;
            case "men_top" -> R.drawable.men_top;
            case "mens_bottom" -> R.drawable.mens_bottom;
            case "women_top" -> R.drawable.women_top;
            case "women_bottom" -> R.drawable.women_bottom;
            case "footwear" -> R.drawable.footwear;
            case "bags" -> R.drawable.bags;
            case "jewellery" -> R.drawable.jewellery;
            case "travel" -> R.drawable.travel;
            default -> R.drawable.zest;
        });
        return image;
    }

    LinearLayout price(Product p) {
        LinearLayout row = row();
        row.addView(text("₹" + p.price, 18, INK, true));
        TextView mrp = text("₹" + p.mrp, 13, MUTED, false);
        mrp.setPaintFlags(mrp.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        pad(mrp, 8, 0);
        row.addView(mrp);
        return row;
    }

    View stepper(Product p, String label, Runnable changed) {
        CartManager state = app.store.data;
        int number = state.quantity(p);
        if (number == 0) {
            TextView add = button(label, false, () -> app.change(p, 1, changed));
            add.setContentDescription(label + " " + p.name);
            return add;
        }
        LinearLayout row = row();
        surface(row, PURPLE, 14, false);
        for (int delta : new int[]{-1, 0, 1}) {
            if (delta == 0) {
                TextView count = text(String.valueOf(number), 16, WHITE, true);
                count.setGravity(Gravity.CENTER);
                flex(row, count);
            } else {
                TextView adjust = button(delta < 0 ? "−" : "+", true, () -> app.change(p, delta, changed));
                adjust.setTextSize(20);
                adjust.setContentDescription((delta < 0 ? "Decrease " : "Increase ") + p.name);
                row.addView(adjust, dp(46), dp(48));
            }
        }
        return row;
    }
}
