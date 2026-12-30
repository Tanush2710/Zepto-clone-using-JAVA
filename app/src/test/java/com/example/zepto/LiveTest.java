package com.example.zepto;

import android.os.Looper;
import java.util.function.BooleanSupplier;
import okhttp3.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

/** Run against the local test server only. Never exercise a production URL. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class LiveTest {
    private void await(BooleanSupplier condition) throws Exception {
        for (int i = 0; i < 300 && !condition.getAsBoolean(); i++) {
            Thread.sleep(30);
            shadowOf(Looper.getMainLooper()).idle();
        }
        assertTrue(condition.getAsBoolean());
    }

    @Test public void receivesPerProductEventFromStaff() throws Exception {
        String key = System.getenv("ZEST_TEST_ADMIN");
        Assume.assumeTrue(key != null && BuildConfig.STORE_URL.equals("http://127.0.0.1:3198"));
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            Store store = controller.get().store;
            await(() -> store.connected);
            CartManager data = store.data;
            data.saveAddress(StoreTest.address());
            data.change(data.catalog.get(0), 1);
            data.change(data.catalog.get(1), 1);
            store.checkout();
            await(() -> !data.orders.isEmpty());
            assertEquals(0, data.count());
            Order receipt = data.orders.get(0);
            String payload = "{\"id\":\"" + receipt.id + "\",\"product\":\"" +
                    receipt.lines.get(0).product.id + "\",\"stage\":0}";
            Request advance = new Request.Builder().url(BuildConfig.STORE_URL + "/admin/advance")
                    .header("Authorization", "Bearer " + key)
                    .post(RequestBody.create(payload, MediaType.get("application/json"))).build();
            try (Response result = new OkHttpClient().newCall(advance).execute()) {
                assertEquals(200, result.code());
            }
            await(() -> data.orders.get(0).lines.get(0).stage == 1);
            assertEquals(0, data.orders.get(0).lines.get(1).stage);
            controller.pause().stop();
            assertFalse(store.connected);
            data.change(data.catalog.get(0), 1);
            store.checkout();
            assertEquals(1, data.count());
            assertNull(data.pending);
        }
    }
}
