package com.example.zepto;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.util.AtomicFile;
import android.util.Log;

import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** One writer for offline state. All mutations and UI notifications happen on the main thread. */
public final class Store extends Application {
    interface Observer {
        void refresh();
        void message(String text);
        void placed();
    }

    static final boolean DEMO = BuildConfig.STORE_URL.isEmpty();
    final Handler main = new Handler(Looper.getMainLooper());
    final Gson gson = new Gson();
    private final ExecutorService disk = Executors.newSingleThreadExecutor();
    private AtomicFile file;
    private LiveStore live;
    private Observer observer;
    CartManager data;
    boolean connected, submitting, loadFailed;
    private Product[] bundled;

    @Override public void onCreate() {
        super.onCreate();
        // Keep device identifiers, pending orders and cached receipts scoped to their store.
        String filename = DEMO ? "demo.json" : "customer-" + UUID.nameUUIDFromBytes(
                BuildConfig.STORE_URL.getBytes(StandardCharsets.UTF_8)) + ".json";
        file = new AtomicFile(new File(getFilesDir(), filename));
        disk.execute(() -> {
            try (Reader assets = new InputStreamReader(getAssets().open("catalog.json"), StandardCharsets.UTF_8)) {
                bundled = gson.fromJson(assets, Product[].class);
                CartManager saved;
                try (Reader input = new InputStreamReader(file.openRead(), StandardCharsets.UTF_8)) {
                    saved = gson.fromJson(input, CartManager.class);
                    if (saved == null) throw new IOException("Missing data");
                } catch (FileNotFoundException firstRun) {
                    saved = new CartManager();
                    saved.catalog.addAll(Arrays.asList(bundled));
                }
                CartManager restored = saved;
                main.post(() -> {
                    data = restored;
                    if (!DEMO) live = new LiveStore(this);
                    if (observer != null) start();
                });
            } catch (Exception error) {
                Log.e("Store", "Unable to read saved data", error);
                main.post(() -> {
                    loadFailed = true;
                    refresh();
                });
            }
        });
    }

    void attach(Observer target) {
        observer = target;
        if (data != null) start();
        else if (loadFailed) refresh();
    }

    void detach(Observer target) {
        if (observer != target) return;
        observer = null;
        main.removeCallbacks(tick);
        if (live != null) live.stop();
    }

    private void start() {
        refresh();
        if (DEMO) tick.run();
        else live.start();
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            boolean changed = false;
            for (Order order : data.orders) changed |= order.advanceDemo(System.currentTimeMillis());
            if (changed) {
                save();
                refresh();
            }
            main.postDelayed(this, 1000);
        }
    };

    void refresh() {
        if (observer != null) observer.refresh();
    }

    void message(String text) {
        if (observer != null) observer.message(text);
    }

    void save() { persist(null); }

    private void persist(Runnable afterWrite) {
        String snapshot = gson.toJson(data);
        disk.execute(() -> {
            FileOutputStream stream = null;
            try {
                stream = file.startWrite();
                stream.write(snapshot.getBytes(StandardCharsets.UTF_8));
                file.finishWrite(stream);
                if (afterWrite != null) main.post(afterWrite);
            } catch (IOException e) {
                file.failWrite(stream);
                main.post(() -> {
                    if (afterWrite != null) submitting = false;
                    message("Could not save changes. Check available storage and retry.");
                    refresh();
                });
            }
        });
    }

    // Persist the request ID before sending. A lost response can be retried safely.
    void checkout() {
        if (submitting) return;
        if (!DEMO && !connected) {
            message("Reconnect to place your order. Your cart is saved.");
            return;
        }
        Order request;
        try {
            request = data.beginCheckout();
        } catch (IllegalStateException invalid) {
            message(invalid.getMessage());
            return;
        }
        submitting = true;
        refresh();
        persist(() -> {
            if (DEMO) accepted(request);
            else live.submit(request);
        });
    }

    void accepted(Order order) {
        if (data.pending == null || !data.pending.id.equals(order.id)) return;
        data.confirm(order);
        submitting = false;
        save();
        if (observer != null) observer.placed();
    }

    boolean validCatalog(List<Product> products) {
        if (products == null || products.size() != bundled.length) return false;
        Set<String> ids = new HashSet<>();
        for (Product item : bundled) ids.add(item.id);
        for (Product item : products) {
            if (!ids.remove(item.id) || item.price < 1 || item.mrp < item.price || item.mrp > 100000
                    || item.name == null || item.category == null || item.unit == null || item.description == null)
                return false;
        }
        return true;
    }
}
