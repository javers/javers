package org.javers.java8support;

import org.javers.core.json.BasicStringSuperTypeAdapter;

import java.time.ZoneId;

/**
 * Serializes {@link ZoneId} and all its implementations, including the package-private
 * {@code java.time.ZoneRegion}, as a zone id string.
 */
class ZoneIdTypeAdapter extends BasicStringSuperTypeAdapter<ZoneId> {

    @Override
    public String serialize(ZoneId sourceValue) {
        return sourceValue.getId();
    }

    @Override
    public ZoneId deserialize(String serializedValue) {
        return ZoneId.of(serializedValue);
    }

    @Override
    public Class<ZoneId> getTypeSuperclass() {
        return ZoneId.class;
    }
}
