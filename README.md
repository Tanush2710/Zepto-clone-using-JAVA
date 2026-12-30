# Zest · Grocery delivery for Android

A Java Android project built from [code-with-naz/Zepto](https://github.com/code-with-naz/Zepto/tree/3cd72a8d40956e3ad365c573b624b176327d2886). A shopper can build a cart offline, confirm a cash-on-delivery order and follow each item as staff pack and dispatch it.

<p>
<img src="docs/shop.png" width="31%" alt="Searchable grocery catalog">
<img src="docs/checkout.png" width="31%" alt="Checkout with saved address and bill">
<img src="docs/orders.png" width="31%" alt="Each product has an independent delivery stage">
</p>

[Three-minute internship walkthrough and interview questions](docs/INTERNSHIP.md)

## Try it in two minutes

Open the folder containing `settings.gradle` in Android Studio with JDK 17, Android SDK 35 and Build Tools 35.0.0. Select **app** and run on Android 6.0 or newer. The default build needs no server, accounts or keys. Command-line builds use the included Gradle 8.9 wrapper. On Windows use `gradlew.bat`.

```sh
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

1. Open **Cart** before adding an item. The app displays “Your cart is empty. Add products to continue.” Checkout is unavailable.
2. Search for milk, tap its photo, and add two packs. Clear the search and add red onions. At the sample prices, the bill is ₹28 × 2 + ₹83 = ₹139. Try removing the last item to check the guard again.
3. In **Settings**, save a fictional Indian address with a 10-digit mobile number and six-digit PIN. Try editing it, adding a second address and selecting one at checkout.
4. Close the app and relaunch in airplane mode. The catalog, images, quantities and saved addresses should still be available.
5. Select **Place demo order**. In **My Orders**, the first line changes after 20 seconds and the second after 25. The simulation uses elapsed wall-clock time and catches up when the app reopens. Editing an address later leaves the original receipt intact.
6. In **Settings**, tap **Test notification**. Android 13 and newer ask for permission. This is a local test. The Firebase setup below enables remote promotional messages.

## Run the live store

The staff service uses Node.js 24 with built-in SQLite and HTTP. It runs on your computer and requires no npm packages. From the project root, run the following in Bash. Keep the printed key private. In PowerShell set `$env:ADMIN_KEY` to a randomly generated secret of at least 20 characters before running Node.

```sh
export ADMIN_KEY="$(node -p 'crypto.randomUUID()')"
echo "$ADMIN_KEY"
node server/store.mjs
```

Visit [the order desk](http://127.0.0.1:3100/) on the same computer. Enter the key. Leave the terminal running. In a second terminal, connect one Android device or emulator running Android 7.0 or newer with USB debugging enabled and run the following.

```sh
adb reverse tcp:3100 tcp:3100
./gradlew -PstoreUrl=http://127.0.0.1:3100 installDebug
```

If you already have the prebuilt USB APK, substitute `adb install -r Zest-USB-debug.apk` for the Gradle command. Repeat the port forwarding after reconnecting USB. For an Android Studio emulator, `-PstoreUrl=http://10.0.2.2:3100` is also supported. Use the same signing key for updates. Uninstalling the app removes its local data and device identity.

Place a two-item order. The desk refreshes every five seconds. Click **Mark packed** beside one product. Watch the corresponding row change immediately on the phone. Then try **Dispatch** and **Mark delivered**. Disconnect the server to demonstrate cached browsing. Live checkout is blocked offline. Restart the service with the same database to reconnect.

<img src="docs/staff.png" alt="Staff order desk with independent product controls" width="760">

The two builds share the same application ID and use separate demo and live data files. The label at the top of Shop identifies the current mode. To return to the simulation, install the demo build or run `./gradlew installDebug` without the URL property.

## Firebase promotional pushes

1. Register Android package `com.example.zepto` in a Firebase project you control. Place its downloaded `google-services.json` in `app/` and rebuild. The Google Services plugin is applied only when that file exists. Never ship a service account key with the app.
2. On a device with Google Play services, choose **Settings → Enable offers**. The app subscribes to the `offers` topic. Users can turn offers off in Settings.
3. Send a test campaign to that topic from Firebase Messaging. For consistent foreground and background handling, an authorized server can send the following data-only message with FCM HTTP v1.

```json
{
  "message": {
    "topic": "offers",
    "data": {
      "title": "Fresh picks",
      "body": "Explore this week’s produce in Zest."
    }
  }
}
```

Use topics only for public promotions. Order and address data must stay out of them. Private line status changes travel over the device’s authenticated foreground stream.

## Engineering notes

| Component | Responsibility |
| --- | --- |
| ProductPage, ProductAdapter, Ui | Filter 14 groceries and 8 apparel or accessory items, display local photos and bind quantities from the cart on every row reuse. |
| CartManager, Address, Order | Apply quantity limits, validate addresses and snapshot accepted prices, items and delivery details. All sample prices are whole rupees. |
| Store | Load a bundled catalog on first use and persist JSON snapshots to private storage with Android AtomicFile on a single writer thread. |
| LiveStore | Use OkHttp server-sent events to reconnect and restore the latest catalog and receipts. Save a pending order identifier before sending it over HTTP. |
| server/store.mjs | Recalculate totals, reject duplicate lines, return the existing receipt on retries and restrict staff updates to one stage at a time. |
| Offers | Manage the optional Firebase topic, notification channel, runtime permission and tap action. |

The server and app share `app/src/main/assets/catalog.json`. Change prices there and restart the server to publish them. Product IDs must stay aligned with the photos in the installed app. The server persists orders in `server/store.sqlite` by default.

## Verification

```sh
./gradlew testDebugUnitTest lintDebug
node --test server/store.test.mjs
bash server/test-android.sh
```

The last command starts an isolated in-memory store on port 3198 for the live Robolectric test. It requires Node.js 24, Bash and a free port. Live and demo tests select the matching build configuration. For Android renders, set `ZEST_SCREENSHOTS` to an existing absolute directory before running the demo tests with `--rerun-tasks`.

## Scope and attribution

This is an educational prototype for supervised demonstrations. Use fictional customer information. The local backend uses a per-installation bearer identifier and one staff key. Clearing app storage loses access to prior orders. Real deployment would need customer authentication and account recovery, individual staff roles, HTTPS, access monitoring, rate limits, a privacy and retention policy, inventory reservations and delivery operations. The app has no real courier integration, payment gateway or SMS verification. The local server binds to loopback by default. Only debug builds permit HTTP to the emulator host and loopback.

The Android starter, photos and bundled font come from the linked repository. This project is independent of Zepto. Credit the starter in a submission, explain your modifications, and obtain appropriate permissions before redistributing third-party assets.
