package com.example.zepto;

import java.util.UUID;

final class Address {
    String id = UUID.randomUUID().toString();
    String label = "Home", recipient = "", phone = "", street = "", city = "", pin = "";

    String problem() {
        if (label.isEmpty() || recipient.length() < 2) return "Enter a label and recipient name.";
        if (!phone.matches("[6-9][0-9]{9}")) return "Enter a 10-digit Indian mobile number.";
        if (street.length() < 5 || city.length() < 2) return "Enter your street address and city.";
        if (!pin.matches("[1-9][0-9]{5}")) return "Enter a valid 6-digit PIN code.";
        return null;
    }

    String summary() {
        return recipient + "  ·  " + phone + "\n" + street + ", " + city + " " + pin;
    }
}
