package com.eventqr.participation;

import com.eventqr.core.common.ApiException;
import java.util.Locale;

public enum ReportFormat {
    CSV, PDF;

    public static ReportFormat parse(String value) {
        try {
            return valueOf(value == null ? "CSV" : value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.invalidField("format", "Choose csv or pdf.");
        }
    }
}
