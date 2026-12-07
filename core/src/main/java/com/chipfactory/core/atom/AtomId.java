package com.chipfactory.core.atom;

import java.util.Objects;

/**
 * Lightweight, Minecraft-independent namespaced identifier for an atom or micro-component
 * (for example {@code chipfactory:raw_iron}).
 */
public record AtomId(String namespace, String path) implements Comparable<AtomId> {

    public AtomId {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(path, "path");
        if (namespace.isBlank() || path.isBlank()) {
            throw new IllegalArgumentException("AtomId namespace and path must be non-blank");
        }
    }

    public static AtomId of(String namespace, String path) {
        return new AtomId(namespace, path);
    }

    public static AtomId chipfactory(String path) {
        return new AtomId("chipfactory", path);
    }

    public static AtomId parse(String raw) {
        Objects.requireNonNull(raw, "raw");
        int sep = raw.indexOf(':');
        if (sep <= 0 || sep == raw.length() - 1) {
            throw new IllegalArgumentException("Invalid AtomId: " + raw);
        }
        return new AtomId(raw.substring(0, sep), raw.substring(sep + 1));
    }

    @Override
    public int compareTo(AtomId other) {
        int ns = this.namespace.compareTo(other.namespace);
        return ns != 0 ? ns : this.path.compareTo(other.path);
    }

    @Override
    public String toString() {
        return namespace + ":" + path;
    }
}
