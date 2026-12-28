package org.javers.repository.mongo;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;

/**
 * Instant as text, always with 9 fraction digits, e.g. <code>2024-05-01T12:00:00.500000000Z</code>,
 * so the text order is the time order.
 */
class SortableInstant {
    private static final DateTimeFormatter FORMAT = new DateTimeFormatterBuilder().appendInstant(9).toFormatter();

    static String serialize(Instant instant) {
        return FORMAT.format(instant);
    }
}
