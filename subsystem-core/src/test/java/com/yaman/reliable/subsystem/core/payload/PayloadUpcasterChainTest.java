package com.yaman.reliable.subsystem.core.payload;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PayloadUpcasterChainTest {

    @Test
    void chainsVersions() {
        PayloadUpcasterChain chain = PayloadUpcasterChain.builder()
                .register(1, (from, payload) -> new PayloadUpcaster.UpcastResult(2, "v2".getBytes(StandardCharsets.UTF_8)))
                .register(2, (from, payload) -> new PayloadUpcaster.UpcastResult(3, "v3".getBytes(StandardCharsets.UTF_8)))
                .build();
        byte[] out = chain.upcastTo(1, 3, "v1".getBytes(StandardCharsets.UTF_8));
        assertArrayEquals("v3".getBytes(StandardCharsets.UTF_8), out);
    }

    @Test
    void rejectsDowncast() {
        PayloadUpcasterChain chain = PayloadUpcasterChain.builder().build();
        assertThrows(IllegalArgumentException.class, () -> chain.upcastTo(2, 1, new byte[0]));
    }
}
