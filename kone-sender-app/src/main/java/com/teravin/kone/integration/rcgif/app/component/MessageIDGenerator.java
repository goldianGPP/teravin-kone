package com.teravin.kone.integration.rcgif.app.component;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class MessageIDGenerator {
    private static final long MAX_VALUE = 0xFFFFFFFFL;
    private final AtomicLong counter = new AtomicLong(1);

    public String generateIncrementalHex() {
        long value = counter.getAndIncrement();
        if (value > MAX_VALUE) {
            counter.set(1);
            value = counter.getAndIncrement();
        }
        return String.format("%08X", value);
    }

}
