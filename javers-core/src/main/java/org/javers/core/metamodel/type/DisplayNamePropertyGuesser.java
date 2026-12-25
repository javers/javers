package org.javers.core.metamodel.type;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

final class DisplayNamePropertyGuesser {

    private static final List<List<String>> NAME_PAIRS = List.of(
            List.of("firstname", "lastname"),
            List.of("firstname", "surname"),
            List.of("givenname", "familyname"),
            List.of("givenname", "surname"),
            List.of("forename", "surname")
    );

    private static final List<String> EXACT_PROPERTIES = List.of(
            "displayname",
            "name",
            "title",
            "label",
            "code",
            "caption"
    );

    private static final String NAME_SUFFIX = "name";

    /**
     * Returns candidate display name property names, in the order their values make up the display name
     * (for a name pair: first name, then last name), or an empty list when no clear
     * display name property is found.
     */
    static List<String> guessDisplayNameProperties(List<String> propertyNames) {
        if (propertyNames == null || propertyNames.isEmpty()) {
            return List.of();
        }

        // Preserve input order while normalizing lookup keys to lowercase and keeping original casing.
        Map<String, String> byLower = new LinkedHashMap<>();
        for (String name : propertyNames) {
            if (name != null && !name.isBlank()) {
                byLower.putIfAbsent(name.toLowerCase(Locale.ROOT), name);
            }
        }

        // 1. Check paired name properties first (e.g., firstName + lastName).
        for (List<String> pair : NAME_PAIRS) {
            List<String> match = matchPair(byLower, pair.get(0), pair.get(1));
            if (!match.isEmpty()) {
                return match;
            }
        }

        // 2. Check exact single-property matches in priority order.
        for (String target : EXACT_PROPERTIES) {
            String match = byLower.get(target);
            if (match != null) {
                return List.of(match);
            }
        }

        // 3. Fallback to the first *Name property (e.g., productName, username, also a lone firstName),
        //    in alphabetical order, so the result doesn't depend on the order of properties.
        Optional<String> firstNameProperty = byLower.keySet().stream()
                .filter(lower -> lower.endsWith(NAME_SUFFIX))
                .sorted()
                .findFirst();
        if (firstNameProperty.isPresent()) {
            return List.of(byLower.get(firstNameProperty.get()));
        }

        // 4. Abstain rather than guessing unrelated properties.
        return List.of();
    }


    private static List<String> matchPair(Map<String, String> byLower, String firstKey, String secondKey) {
        String first = byLower.get(firstKey);
        String second = byLower.get(secondKey);
        return (first != null && second != null) ? List.of(first, second) : List.of();
    }
}
