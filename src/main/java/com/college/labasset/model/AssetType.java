package com.college.labasset.model;

public enum AssetType {

    COMPUTER('c'),
    CPU('p'),
    MOUSE('m'),
    KEYBOARD('k'),
    CHAIR('h');

    private final char code;

    AssetType(char code) {
        this.code = code;
    }

    public char getCode() {
        return code;
    }

    // Optional: convert char to enum (useful while parsing asset codes)
    public static AssetType fromCode(char code) {
        for (AssetType type : AssetType.values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("Invalid asset type code: " + code);
    }
}
