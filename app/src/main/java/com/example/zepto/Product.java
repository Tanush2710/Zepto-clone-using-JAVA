package com.example.zepto;

import java.util.Locale;

/** Product IDs are also the stable names of the bundled photos. Prices are whole INR. */
public final class Product {
    String id, name, category, unit, description;
    int price, mrp;

    int discount() {
        return (mrp - price) * 100 / mrp;
    }

    boolean matches(String filter, String query) {
        return ("All".equals(filter) || category.equals(filter))
                && (name + " " + category + " " + unit).toLowerCase(Locale.ROOT)
                .contains(query.trim().toLowerCase(Locale.ROOT));
    }
}
