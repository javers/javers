package org.javers.core.metamodel.scanner;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class DisplayFieldGuesser {

    private static final List<List<String>> NAME_PAIRS = List.of(
            List.of("firstname", "lastname"),
            List.of("firstname", "surname"),
            List.of("givenname", "familyname"),
            List.of("givenname", "surname"),
            List.of("forename", "surname")
    );

    private static final List<String> EXACT_FIELDS = List.of(
            "displayname",
            "name",
            "title",
            "label",
            "code",
            "caption"
    );

    /**
     * Returns candidate display field names in display order, or an empty list when no clear
     * display field is found.
     */
    public static List<String> guessDisplayFields(List<String> fieldNames) {
        if (fieldNames == null || fieldNames.isEmpty()) {
            return List.of();
        }

        // Preserve input order while normalizing lookup keys to lowercase and keeping original casing.
        Map<String, String> byLower = new LinkedHashMap<>();
        for (String name : fieldNames) {
            if (name != null && !name.isBlank()) {
                byLower.putIfAbsent(name.toLowerCase(Locale.ROOT), name);
            }
        }

        // 1. Check paired name fields first (e.g., firstName + lastName).
        for (List<String> pair : NAME_PAIRS) {
            List<String> match = matchPair(byLower, pair.get(0), pair.get(1));
            if (!match.isEmpty()) {
                return match;
            }
        }

        // 2. Check exact single-field matches in priority order.
        for (String target : EXACT_FIELDS) {
            String match = byLower.get(target);
            if (match != null) {
                return List.of(match);
            }
        }

        // 3. Fallback to any remaining *Name field (e.g., productName, username), excluding name parts.
        String nameSuffix = EXACT_FIELDS.get(EXACT_FIELDS.indexOf("name"));
        for (Map.Entry<String, String> entry : byLower.entrySet()) {
            String lower = entry.getKey();
            if (lower.endsWith(nameSuffix)) {
                return List.of(entry.getValue());
            }
        }

        // 4. Abstain rather than guessing unrelated fields.
        return List.of();
    }


    private static List<String> matchPair(Map<String, String> byLower, String firstKey, String secondKey) {
        String first = byLower.get(firstKey);
        String second = byLower.get(secondKey);
        return (first != null && second != null) ? List.of(first, second) : List.of();
    }
}