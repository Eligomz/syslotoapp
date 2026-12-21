package com.sysloto.app.infrastructure.web;

import com.sysloto.app.domain.seller.Seller;

public final class SellerInitials {

    private SellerInitials() {
    }

    public static String from(Seller seller) {
        if (seller == null) {
            return "";
        }
        return from(seller.getName(), seller.getLastname());
    }

    public static String from(String name, String lastname) {
        return firstChar(name) + firstChar(lastname);
    }

    private static String firstChar(String value) {
        if (value == null) {
            return "";
        }
        var trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        return trimmed.substring(0, 1);
    }
}
