package com.example.zepto;

import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import java.util.*;
import static com.example.zepto.Ui.*;
import static android.view.ViewGroup.LayoutParams.*;

final class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.Holder> {
    private final MainActivity app;
    private final Ui ui;
    private List<Product> products = Collections.emptyList();
    private final Runnable fresh;

    ProductAdapter(MainActivity app, Runnable fresh) {
        this.app = app;
        this.ui = app.ui;
        this.fresh = fresh;
    }

    void filter() {
        List<Product> previous = products;
        List<Product> next = new ArrayList<>();
        for (Product p : app.store.data.catalog) {
            if (p.matches(app.category, app.query)) next.add(p);
        }
        // Position zero is the changing aisle banner or search heading.
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return previous.size() + 1; }
            @Override public int getNewListSize() { return next.size() + 1; }

            @Override public boolean areItemsTheSame(int before, int after) {
                if (before == 0 || after == 0) return before == after;
                return previous.get(before - 1).id.equals(next.get(after - 1).id);
            }

            @Override public boolean areContentsTheSame(int before, int after) {
                // A live catalog update replaces the product objects, including any new prices.
                return before != 0 && previous.get(before - 1) == next.get(after - 1);
            }
        });
        products = next;
        diff.dispatchUpdatesTo(this);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final LinearLayout panel;
        Holder(LinearLayout panel) { super(panel); this.panel = panel; }
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        LinearLayout panel = ui.column();
        RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        int gap = ui.dp(5);
        lp.setMargins(gap, gap, gap, gap);
        panel.setLayoutParams(lp);
        return new Holder(panel);
    }

    @Override public int getItemViewType(int position) { return position == 0 ? 0 : 1; }
    @Override public int getItemCount() { return products.size() + 1; }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        LinearLayout panel = holder.panel;
        panel.removeAllViews();
        if (position == 0) {
            header(panel);
            return;
        }
        Product p = products.get(position - 1);
        ui.surface(panel, WHITE, 20, true);
        ui.pad(panel, 12, 12);
        panel.setOnClickListener(v -> {
            app.detail = p.id;
            app.show();
        });
        FrameLayout image = new FrameLayout(app);
        image.addView(ui.photo(p), MATCH_PARENT, MATCH_PARENT);
        TextView discount = ui.text(p.discount() + "% OFF", 11, GREEN, true);
        discount.setBackground(ui.shape(MINT, 8));
        ui.pad(discount, 6, 4);
        image.addView(discount, WRAP_CONTENT, WRAP_CONTENT);
        panel.addView(image, MATCH_PARENT, ui.dp(112));
        TextView name = ui.text(p.name, 16, INK, true);
        name.setLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ui.add(panel, name, 10);
        ui.add(panel, ui.text(p.unit, 13, MUTED, false), 3);
        ui.add(panel, ui.price(p), 8);
        ui.add(panel, ui.stepper(p, "+  Add", () -> {
            int index = holder.getBindingAdapterPosition();
            if (index != RecyclerView.NO_POSITION) notifyItemChanged(index);
        }), 10);
    }

    private void header(LinearLayout panel) {
        boolean home = app.category.equals("All") && app.query.isEmpty();
        if (home) {
            LinearLayout banner = ui.row();
            banner.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{0xff301160, 0xff7436d8}));
            ((GradientDrawable) banner.getBackground()).setCornerRadius(ui.dp(22));
            banner.setClipToOutline(true);
            banner.setOnClickListener(v -> fresh.run());
            LinearLayout copy = ui.column();
            copy.setPadding(ui.dp(18), ui.dp(18), 0, ui.dp(18));
            ui.add(copy, ui.text("THE FRESH AISLE", 11, 0xffc6ff9c, true), 0);
            TextView label = ui.title("Fresh picks", 23);
            label.setTextColor(WHITE);
            ui.add(copy, label, 5);
            ui.add(copy, ui.text("Shop produce  →", 14, WHITE, true), 12);
            ui.flex(banner, copy);
            ImageView leaves = new ImageView(app);
            leaves.setImageResource(R.drawable.corianderc);
            leaves.setRotation(-12);
            leaves.setScaleType(ImageView.ScaleType.CENTER_CROP);
            banner.addView(leaves, ui.dp(120), ui.dp(128));
            ui.add(panel, banner, 0);
        }
        String title = products.isEmpty() ? "No products found" : home ? "Everyday favourites"
                : app.query.isEmpty() ? app.category : "Search results";
        ui.add(panel, ui.title(title, 20), home ? 17 : 4);
        if (products.isEmpty()) ui.add(panel, ui.body("Try a different search or choose All."), 8);
    }
}
