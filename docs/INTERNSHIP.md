# Zest project walkthrough

## Credit the starting point

Name [code-with-naz/Zepto](https://github.com/code-with-naz/Zepto) as the Android starter and credit the original artwork. Describe the changes you can explain and demonstrate. Follow your internship’s disclosure rules for AI assistance.

## A three-minute demo

| Time | Show | Explain |
| --- | --- | --- |
| 0:00–0:25 | Open the empty cart and switch back to Shop. | The guard exists in the screen and in the checkout logic, so an empty cart cannot produce a receipt. |
| 0:25–0:55 | Search for milk. Open its details, add two packs and one onion pack. | Quantity belongs to a product ID. Scrolling, filtering and reopening the screen preserve it. ₹28 × 2 + ₹83 = ₹139. |
| 0:55–1:20 | In Settings, enter an invalid PIN, correct it and save. | Validation keeps bad details out. The saved address can be edited or deleted. Use fictional data. |
| 1:20–1:50 | Restart offline. Show the same cart and photos. | The app bundles the first catalog and stores the last successful data snapshot in private storage. Live checkout waits for connectivity. |
| 1:50–2:35 | Restore connectivity and place the order. Use the staff desk to pack only the milk. | My Orders shows the milk as Packed and onions as Confirmed. Each order line has its own stage. |
| 2:35–3:00 | Show the notification test and the automated checks. | Identify which features are local, server-backed or require Firebase. |

For the standalone build, show the demo label and wait about 21 seconds after placing the order. The first product advances before the second. Explain that this mode simulates delivery. The USB build is the demonstration of a real server event.

## Questions worth rehearsing

**Why did the original total go stale?** The starter computed the amount once when the activity opened. The new cart derives it from current quantities and integer unit prices. The server calculates it again using its own catalog.

**What if the server accepts an order and the reply is lost?** The app saves a pending UUID before sending. Both the streamed receipt and the HTTP reply can confirm it. A retry with the same identifier returns the existing receipt. A second confirmation cannot erase a new basket.

**Why server-sent events?** The phone sends normal HTTP requests for checkout. Status updates flow from the store to the phone in one direction. Reconnecting downloads the latest snapshot. For a large order history, switch to paginated receipts and incremental events.

**Why preserve a copy of the address?** A receipt records what was agreed at purchase. The address editor replaces an entry without mutating the address retained by an earlier order.

**How would you prepare for paying customers?** Start with real accounts and staff authorization, inventory checks, encrypted transport, data retention controls, operational monitoring and a delivery partner. Add a payment provider with server-verified callbacks if online payments become necessary.

## Evidence to bring

- [Shop](shop.png), [product](product.png), [cart](cart.png), [checkout](checkout.png), [orders](orders.png) and [settings](settings.png) are Android views rendered in Robolectric.
- The [staff order desk](staff.png) is a browser capture of the running service.
- [Build and test commands](../README.md#verification) cover the Android demo, real client-to-server event delivery and the API.
- A recording from your own phone and a short explanation of one change you made yourself are useful additions.
