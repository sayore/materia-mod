package com.chipfactory.core.atom;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Bounded buffer of atoms attached to an EdgePort or internal machine storage.
 */
public final class AtomBuffer {

    private final long capacity;
    private final Map<AtomId, Long> contents = new LinkedHashMap<>();
    private long totalStored = 0L;

    public AtomBuffer(long capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be > 0");
        }
        this.capacity = capacity;
    }

    public long capacity() {
        return capacity;
    }

    public long totalStored() {
        return totalStored;
    }

    public long freeSpace() {
        return capacity - totalStored;
    }

    public boolean isEmpty() {
        return totalStored == 0L;
    }

    public boolean isFull() {
        return totalStored >= capacity;
    }

    public long amountOf(AtomId atom) {
        return contents.getOrDefault(atom, 0L);
    }

    public Map<AtomId, Long> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(contents));
    }

    public long insert(AtomId atom, long amount) {
        Objects.requireNonNull(atom, "atom");
        if (amount <= 0) {
            return 0L;
        }
        long accepted = Math.min(amount, freeSpace());
        if (accepted <= 0) {
            return 0L;
        }
        contents.merge(atom, accepted, Long::sum);
        totalStored += accepted;
        return accepted;
    }

    public long extract(AtomId atom, long maxAmount) {
        Objects.requireNonNull(atom, "atom");
        if (maxAmount <= 0) {
            return 0L;
        }
        long current = contents.getOrDefault(atom, 0L);
        long taken = Math.min(current, maxAmount);
        if (taken <= 0) {
            return 0L;
        }
        long remaining = current - taken;
        if (remaining == 0L) {
            contents.remove(atom);
        } else {
            contents.put(atom, remaining);
        }
        totalStored -= taken;
        return taken;
    }

    /**
     * Extracts a single atom of any type (FIFO insertion order), returning null if empty.
     */
    public AtomId extractOneAny() {
        if (contents.isEmpty()) {
            return null;
        }
        var it = contents.entrySet().iterator();
        var entry = it.next();
        AtomId id = entry.getKey();
        long remaining = entry.getValue() - 1L;
        if (remaining <= 0L) {
            it.remove();
        } else {
            entry.setValue(remaining);
        }
        totalStored -= 1L;
        return id;
    }

    public AtomId peekAny() {
        return contents.isEmpty() ? null : contents.keySet().iterator().next();
    }

    public void clear() {
        contents.clear();
        totalStored = 0L;
    }

    public AtomBuffer copy() {
        AtomBuffer copy = new AtomBuffer(this.capacity);
        copy.contents.putAll(this.contents);
        copy.totalStored = this.totalStored;
        return copy;
    }
}
