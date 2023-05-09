package com.teravin.kone.integration.rcgif.app;

public enum EndianSize {

    BIG("80"),
    SMALL("81");

    private final String endian;

    EndianSize(String endian) {
        this.endian = endian;
    }

    public String getEndian(){
        return endian;
    }
}
