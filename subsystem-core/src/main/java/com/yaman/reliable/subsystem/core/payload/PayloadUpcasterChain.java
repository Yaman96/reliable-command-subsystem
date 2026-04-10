package com.yaman.reliable.subsystem.core.payload;

import java.util.HashMap;
import java.util.Map;

/**
 * Applies upcasters keyed by source schema version (each step: v -&gt; v+1).
 */
public final class PayloadUpcasterChain {

    private final Map<Integer, PayloadUpcaster> byFromVersion;

    public PayloadUpcasterChain(Map<Integer, PayloadUpcaster> byFromVersion) {
        this.byFromVersion = Map.copyOf(byFromVersion);
    }

    public static Builder builder() {
        return new Builder();
    }

    public byte[] upcastTo(int storedVersion, int targetVersion, byte[] payload) {
        if (storedVersion == targetVersion) {
            return payload;
        }
        if (storedVersion > targetVersion) {
            throw new IllegalArgumentException("Cannot downcast from " + storedVersion + " to " + targetVersion);
        }
        byte[] current = payload;
        int ver = storedVersion;
        while (ver < targetVersion) {
            PayloadUpcaster step = byFromVersion.get(ver);
            if (step == null) {
                throw new IllegalStateException("No upcaster registered for schema version " + ver);
            }
            PayloadUpcaster.UpcastResult r = step.upcast(ver, current);
            if (r.toVersion() != ver + 1) {
                throw new IllegalStateException("Upcaster for " + ver + " must advance to " + (ver + 1) + ", got " + r.toVersion());
            }
            ver = r.toVersion();
            current = r.payload();
        }
        return current;
    }

    public static final class Builder {
        private final Map<Integer, PayloadUpcaster> map = new HashMap<>();

        public Builder register(int fromVersion, PayloadUpcaster upcaster) {
            map.put(fromVersion, upcaster);
            return this;
        }

        public PayloadUpcasterChain build() {
            return new PayloadUpcasterChain(map);
        }
    }
}
