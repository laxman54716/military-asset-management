package com.assetmanagement.util;

import java.time.LocalDate;
import java.util.UUID;

public final class ReferenceGenerator {

    private ReferenceGenerator() {
    }

    public static String nextReference(String prefix) {
        return prefix + "-" + LocalDate.now().getYear() + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
