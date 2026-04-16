package com.act7.services;

import com.act7.model.pokeEntity;
import com.google.cloud.firestore.DocumentSnapshot;

import java.util.HashMap;
import java.util.Map;
import java.util.Locale;

public final class BattleFirestoreMapper {

    private BattleFirestoreMapper() {}

    public static pokeEntity toBattleEntity(DocumentSnapshot snapshot) {
        pokeEntity mapped = snapshot.toObject(pokeEntity.class);
        if (mapped == null) {
            mapped = new pokeEntity();
        }

        Map<String, Object> data = snapshot.getData();
        if (data == null || data.isEmpty()) {
            return mapped;
        }

        Integer vida1 = extractVida(data, "pokemon1");
        Integer vida2 = extractVida(data, "pokemon2");

        if (vida1 != null) {
            mapped.setPokemon1Vida(Math.max(0, vida1));
        }
        if (vida2 != null) {
            mapped.setPokemon2Vida(Math.max(0, vida2));
        }

        return mapped;
    }

    private static Integer extractVida(Map<String, Object> data, String pokemonKey) {
        Integer nestedValue = extractNestedVida(data, pokemonKey);
        if (nestedValue != null) {
            return nestedValue;
        }

        String[] directKeys = new String[] {
                pokemonKey + "Vida",
                pokemonKey + "vida",
                pokemonKey + "_vida",
                pokemonKey + "HP",
                pokemonKey + "Hp",
                pokemonKey + "hp",
                pokemonKey + "Health",
                pokemonKey + "health",
                pokemonKey + "_health"
        };

        for (String key : directKeys) {
            Integer value = asInteger(data.get(key));
            if (value != null) {
                return value;
            }
        }

        String normalizedPokemonKey = normalizeToken(pokemonKey);
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            String normalizedKey = normalizeToken(entry.getKey());
            if (normalizedKey.contains(normalizedPokemonKey) && containsLifeToken(normalizedKey)) {
                Integer value = asInteger(entry.getValue());
                if (value != null) {
                    return value;
                }
            }
        }

        return null;
    }

    private static Integer extractNestedVida(Map<String, Object> data, String pokemonKey) {
        Object nested = findByKeyIgnoreCase(data, pokemonKey);
        if (!(nested instanceof Map<?, ?> nestedMap)) {
            return null;
        }

        String[] nestedKeys = new String[] {
                "vida",
                "hp",
                "HP",
                "health",
                "Health",
                "salud",
                "vidaActual",
                "hpActual",
                "healthPoints"
        };

        for (String nestedKey : nestedKeys) {
            Integer nestedValue = asInteger(findInMapIgnoreCase(nestedMap, nestedKey));
            if (nestedValue != null) {
                return nestedValue;
            }
        }

        for (Map.Entry<?, ?> entry : nestedMap.entrySet()) {
            if (!(entry.getKey() instanceof String nestedEntryKey)) {
                continue;
            }
            if (containsLifeToken(normalizeToken(nestedEntryKey))) {
                Integer nestedValue = asInteger(entry.getValue());
                if (nestedValue != null) {
                    return nestedValue;
                }
            }
        }

        return null;
    }

    public static Map<String, Object> toFirestoreData(pokeEntity battle) {
        int vida1 = Math.max(0, battle.getPokemon1Vida());
        int vida2 = Math.max(0, battle.getPokemon2Vida());

        Map<String, Object> data = new HashMap<>();
        data.put("pokemon1Vida", vida1);
        data.put("pokemon2Vida", vida2);

        Map<String, Object> pokemon1 = new HashMap<>();
        pokemon1.put("vida", vida1);
        data.put("pokemon1", pokemon1);

        Map<String, Object> pokemon2 = new HashMap<>();
        pokemon2.put("vida", vida2);
        data.put("pokemon2", pokemon2);

        return data;
    }

    private static Object findByKeyIgnoreCase(Map<String, Object> data, String key) {
        Object exact = data.get(key);
        if (exact != null) {
            return exact;
        }

        for (Map.Entry<String, Object> entry : data.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }

        return null;
    }

    private static Object findInMapIgnoreCase(Map<?, ?> data, String key) {
        Object exact = data.get(key);
        if (exact != null) {
            return exact;
        }

        for (Map.Entry<?, ?> entry : data.entrySet()) {
            if (entry.getKey() instanceof String mapKey && mapKey.equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }

        return null;
    }

    private static String normalizeToken(String value) {
        if (value == null) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static boolean containsLifeToken(String normalizedKey) {
        return normalizedKey.contains("vida")
                || normalizedKey.contains("hp")
                || normalizedKey.contains("health")
                || normalizedKey.contains("salud");
    }

    private static Integer asInteger(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text) {
            String trimmed = text.trim();
            if (trimmed.isEmpty()) {
                return null;
            }
            try {
                return (int) Math.round(Double.parseDouble(trimmed));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}