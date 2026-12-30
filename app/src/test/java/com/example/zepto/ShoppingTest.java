package com.example.zepto;

import android.graphics.*;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import java.io.*;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ShoppingTest {
    private MainActivity activity;

    private void settle() {
        shadowOf(Looper.getMainLooper()).idle();
        View root = activity.findViewById(R.id.root);
        int w = View.MeasureSpec.makeMeasureSpec(1170, View.MeasureSpec.EXACTLY);
        int h = View.MeasureSpec.makeMeasureSpec(2532, View.MeasureSpec.EXACTLY);
        root.measure(w, h);
        root.layout(0, 0, 1170, 2532);
    }

    private void capture(String name) throws IOException {
        settle();
        String dir = System.getenv("ZEST_SCREENSHOTS");
        if (dir == null) return;
        Bitmap image = Bitmap.createBitmap(1170, 2532, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.drawColor(0xfffaf9fe);
        activity.findViewById(R.id.root).draw(canvas);
        try (FileOutputStream file = new FileOutputStream(new File(dir, name + ".png"))) {
            image.compress(Bitmap.CompressFormat.PNG, 100, file);
        }
        image.recycle();
    }

    private TextView find(View view, String label) {
        if (view instanceof TextView t && t.getText().toString().startsWith(label)) return t;
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = find(group.getChildAt(i), label);
                if (found != null) return found;
            }
        }
        return null;
    }

    private TextView text(String value) {
        settle();
        TextView found = find(activity.findViewById(R.id.root), value);
        assertNotNull(value, found);
        return found;
    }

    private void fields(View view, java.util.List<EditText> inputs) {
        if (view instanceof EditText input) inputs.add(input);
        if (view instanceof ViewGroup parent) {
            for (int i = 0; i < parent.getChildCount(); i++) fields(parent.getChildAt(i), inputs);
        }
    }

    private androidx.appcompat.app.AlertDialog dialog() {
        return (androidx.appcompat.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
    }

    @Test public void demoFromEmptyCartToReceipt() throws Exception {
        org.junit.Assume.assumeTrue(Store.DEMO);
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = controller.get();
            Store store = activity.store;
            for (int i = 0; i < 100 && store.data == null; i++) {
                Thread.sleep(20);
                shadowOf(Looper.getMainLooper()).idle();
            }
            assertNotNull(store.data);
            activity.go(R.id.cart);
            text(CartManager.EMPTY);
            assertNull(find(activity.findViewById(R.id.root), "Checkout"));
            text("Browse groceries").performClick();
            capture("shop");
            var searches = new java.util.ArrayList<EditText>();
            fields(activity.findViewById(R.id.root), searches);
            EditText search = searches.get(0);
            search.setText("nothing-matches-this");
            text("No products found");
            search.setText(" miLK ");
            text("Amul Taaza Milk");
            assertNull(find(activity.findViewById(R.id.root), "Red Onions"));
            search.setText("");
            text("Fresh").performClick();
            text("Red Onions");
            assertNull(find(activity.findViewById(R.id.root), "Amul Taaza Milk"));
            text("All").performClick();
            ((View) text("Amul Taaza Milk").getParent()).performClick();
            capture("product");
            text("Add to Cart").performClick();
            text("View cart").performClick();
            assertEquals(28, store.data.total(false));
            text("Remove").performClick();
            text(CartManager.EMPTY);
            activity.go(R.id.settings);
            text("+  Add address").performClick();
            dialog().getButton(-1).performClick();
            assertTrue(dialog().isShowing());
            var inputs = new java.util.ArrayList<EditText>();
            fields(dialog().getWindow().getDecorView(), inputs);
            assertEquals(6, inputs.size());
            String[] values = {"Home", "Demo Shopper", "9000000000", "12 Market Road", "Pune", "411001"};
            for (int i = 0; i < values.length; i++) inputs.get(i).setText(values[i]);
            dialog().getButton(-1).performClick();
            text("Edit").performClick();
            inputs.clear();
            fields(dialog().getWindow().getDecorView(), inputs);
            inputs.get(0).setText("Office");
            dialog().getButton(-1).performClick();
            assertEquals("Office", store.data.selected().label);
            text("Delete").performClick();
            dialog().getButton(-1).performClick();
            settle();
            assertNull(store.data.selected());
            store.data.saveAddress(StoreTest.address());
            activity.refresh();
            capture("settings");
            shadowOf(store).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
            text("Test notification").performClick();
            assertEquals(1, shadowOf(store.getSystemService(android.app.NotificationManager.class)).size());
            store.data.change(store.data.catalog.get(0), 2);
            store.data.change(store.data.catalog.get(1), 1);
            store.save();
            activity.go(R.id.cart);
            capture("cart");
            for (int i = 0; i < 100; i++) {
                if (new File(store.getFilesDir(), "demo.json").exists()) {
                    try (var reader = new FileReader(new File(store.getFilesDir(), "demo.json"))) {
                        CartManager restored = store.gson.fromJson(reader, CartManager.class);
                        if (restored.count() == 3) break;
                    }
                }
                Thread.sleep(10);
            }
            try (var reader = new FileReader(new File(store.getFilesDir(), "demo.json"))) {
                CartManager restored = store.gson.fromJson(reader, CartManager.class);
                assertEquals(139, restored.total(false));
                assertEquals(store.data.catalog.size(), restored.catalog.size());
                assertEquals("Home", restored.selected().label);
            }
            text("Checkout").performClick();
            capture("checkout");
            text("Place demo order").performClick();
            for (int i = 0; i < 100 && store.data.orders.isEmpty(); i++) {
                Thread.sleep(20);
                shadowOf(Looper.getMainLooper()).idle();
            }
            assertEquals(0, store.data.count());
            assertEquals(139, store.data.orders.get(0).total);
            store.data.orders.get(0).advanceDemo(System.currentTimeMillis() + 41000);
            activity.refresh();
            text("Packed");
            text("Out for delivery");
            capture("orders");
        }
    }
}
