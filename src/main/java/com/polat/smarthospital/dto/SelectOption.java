package com.polat.smarthospital.dto;

/** Seçim kutusunda gösterilen değer ve etiket. */
public record SelectOption(String value, String label) {

    public static SelectOption of(Object value, String label) {
        return new SelectOption(value.toString(), label);
    }
}
