package com.hotel.booking.enums;

public enum DocumentType {
    CCCD("Căn cước công dân"),
    BIRTH_CERTIFICATE("Giấy khai sinh"),
    PASSPORT("Hộ chiếu");

    private final String label;

    DocumentType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
