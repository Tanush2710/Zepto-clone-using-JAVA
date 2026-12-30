package com.example.zepto;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;
import okhttp3.*;
import okhttp3.sse.*;

/** Foreground event stream. Every reconnect gets a current snapshot, including missed changes. */
final class LiveStore {
    private static class Snapshot {
        List<Product> catalog;
        List<Order> orders;
    }

    private final Store store;
    private final OkHttpClient client = new OkHttpClient.Builder()
            .followRedirects(false).readTimeout(45, TimeUnit.SECONDS).build();
    private EventSource stream;
    private final Runnable reconnect = this::start;

    LiveStore(Store store) { this.store = store; }

    private Request.Builder request(String path) {
        return new Request.Builder().url(BuildConfig.STORE_URL + path)
                .header("Authorization", "Bearer " + store.data.deviceKey);
    }

    void stop() {
        store.main.removeCallbacks(reconnect);
        if (stream != null) stream.cancel();
        stream = null;
        store.connected = false;
    }

    void start() {
        stop();
        stream = EventSources.createFactory(client).newEventSource(request("/events").build(),
                new EventSourceListener() {
            @Override public void onEvent(EventSource source, String id, String type, String json) {
                try {
                    Snapshot snapshot = store.gson.fromJson(json, Snapshot.class);
                    if (!store.validCatalog(snapshot.catalog) || snapshot.orders == null)
                        throw new IllegalArgumentException();
                    store.main.post(() -> {
                        if (source != stream) return;
                        store.connected = true;
                        store.data.catalog = snapshot.catalog;
                        store.data.orders = snapshot.orders;
                        if (store.data.pending != null) {
                            for (Order order : snapshot.orders) {
                                if (order.id.equals(store.data.pending.id)) {
                                    store.accepted(order);
                                    return;
                                }
                            }
                        }
                        store.save();
                        store.refresh();
                    });
                } catch (RuntimeException invalid) {
                    source.cancel();
                    retry(source);
                }
            }

            @Override public void onClosed(EventSource source) { retry(source); }
            @Override public void onFailure(EventSource source, Throwable error, Response response) {
                retry(source);
            }
        });
    }

    private void retry(EventSource source) {
        store.main.post(() -> {
            if (stream != source) return;
            stop();
            store.refresh();
            store.main.postDelayed(reconnect, 5000);
        });
    }

    void submit(Order order) {
        Request request = request("/orders").post(RequestBody.create(store.gson.toJson(order),
                MediaType.get("application/json"))).build();
        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) { failed(order, false); }
            @Override public void onResponse(Call call, Response response) {
                try (Response close = response) {
                    if (!response.isSuccessful()) {
                        failed(order, response.code() == 422);
                        return;
                    }
                    Order receipt = store.gson.fromJson(response.body().string(), Order.class);
                    if (receipt == null || !order.id.equals(receipt.id)) throw new IOException();
                    store.main.post(() -> store.accepted(receipt));
                } catch (IOException | RuntimeException invalid) {
                    failed(order, false);
                }
            }
        });
    }

    private void failed(Order order, boolean rejected) {
        store.main.post(() -> {
            if (store.data.pending != order) return;
            store.submitting = false;
            if (rejected) {
                store.data.pending = null;
                store.save();
                start();
            }
            store.refresh();
            store.message(rejected ? "Order declined. Review prices and delivery details."
                    : "Confirmation unavailable. Retry this order to check its status.");
        });
    }
}
