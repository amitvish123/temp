package com.examcontest.qpc.config;

import org.apache.commons.text.similarity.CosineSimilarity;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Simple cosine similarity implementation for text comparison
 * Uses TF (Term Frequency) vectorization
 */
@Component
public class TextSimilarityUtil {

    /**
     * Calculate cosine similarity between two texts
     * Returns a value between 0.0 (completely different) and 1.0 (identical)
     */
    public double calculateSimilarity(String text1, String text2) {
        if (text1 == null || text2 == null) return 0.0;
        if (text1.equals(text2)) return 1.0;

        // Normalize and tokenize
        List<String> tokens1 = tokenize(text1);
        List<String> tokens2 = tokenize(text2);

        if (tokens1.isEmpty() || tokens2.isEmpty()) return 0.0;

        // Create frequency vectors
        Map<String, Integer> vector1 = createFrequencyVector(tokens1);
        Map<String, Integer> vector2 = createFrequencyVector(tokens2);

        // Calculate cosine similarity
        return cosineSimilarity(vector1, vector2);
    }

    /**
     * Tokenize text into words
     * - Convert to lowercase
     * - Remove special characters
     * - Split by whitespace
     * - Remove stop words (optional, basic implementation)
     */
    private List<String> tokenize(String text) {
        // Normalize: lowercase and remove special chars except spaces
        String normalized = text.toLowerCase()
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        // Split into tokens
        String[] tokens = normalized.split("\\s+");

        // Remove very short tokens and basic stop words
        List<String> filtered = new ArrayList<>();
        Set<String> stopWords = getBasicStopWords();

        for (String token : tokens) {
            if (token.length() > 2 && !stopWords.contains(token)) {
                filtered.add(token);
            }
        }

        return filtered;
    }

    /**
     * Create frequency vector (term frequency map)
     */
    private Map<String, Integer> createFrequencyVector(List<String> tokens) {
        Map<String, Integer> vector = new HashMap<>();
        for (String token : tokens) {
            vector.merge(token, 1, Integer::sum);
        }
        return vector;
    }

    /**
     * Calculate cosine similarity between two frequency vectors
     * Formula: cos(θ) = (A · B) / (||A|| × ||B||)
     */
    private double cosineSimilarity(Map<String, Integer> vector1, Map<String, Integer> vector2) {
        // Get all unique terms
        Set<String> allTerms = new HashSet<>();
        allTerms.addAll(vector1.keySet());
        allTerms.addAll(vector2.keySet());

        // Calculate dot product
        double dotProduct = 0.0;
        for (String term : allTerms) {
            int freq1 = vector1.getOrDefault(term, 0);
            int freq2 = vector2.getOrDefault(term, 0);
            dotProduct += freq1 * freq2;
        }

        // Calculate magnitudes
        double magnitude1 = Math.sqrt(vector1.values().stream()
                .mapToDouble(v -> v * v)
                .sum());

        double magnitude2 = Math.sqrt(vector2.values().stream()
                .mapToDouble(v -> v * v)
                .sum());

        // Avoid division by zero
        if (magnitude1 == 0.0 || magnitude2 == 0.0) {
            return 0.0;
        }

        return dotProduct / (magnitude1 * magnitude2);
    }

    /**
     * Basic English stop words (common words that don't add much meaning)
     * Can be expanded based on your domain
     */
    private Set<String> getBasicStopWords() {
        return new HashSet<>(Arrays.asList(
                "the", "is", "at", "which", "on", "a", "an", "and", "or", "but",
                "in", "with", "to", "for", "of", "as", "by", "from", "this", "that",
                "these", "those", "was", "were", "been", "be", "have", "has", "had",
                "do", "does", "did", "will", "would", "should", "could", "may", "might",
                "it", "its", "are", "not", "can", "his", "her", "their", "there"
        ));
    }

    /**
     * Calculate similarity score as percentage (0-100)
     */
    public int getSimilarityPercentage(String text1, String text2) {
        return (int) Math.round(calculateSimilarity(text1, text2) * 100);
    }

    /**
     * Check if two texts are similar above a threshold
     */
    public boolean areSimilar(String text1, String text2, double threshold) {
        return calculateSimilarity(text1, text2) >= threshold;
    }


    private final CosineSimilarity cosineSimilarity = new CosineSimilarity();

    public double calculateTextSimilarity(String text1, String text2) {

        if (text1 == null || text2 == null || text1.isEmpty() || text2.isEmpty()) {
            return 0.0;
        }
        text1 = preprocessText(text1);
        text2 = preprocessText(text2);

        Map<CharSequence, Integer> vec1 = convertToCharSequenceMap(text1);
        Map<CharSequence, Integer> vec2 = convertToCharSequenceMap(text2);

        return cosineSimilarity.cosineSimilarity(vec1, vec2);
    }

    private String preprocessText(String text) {
        return text.toLowerCase()
                .replaceAll("option [a-d]", "OPTION") // normalize options
                .replaceAll("\\d+", "NUM") // normalize numbers
                .replaceAll("\\s+", " ")
                .trim();
    }

    private Map<CharSequence, Integer> convertToCharSequenceMap(String text) {
        Map<CharSequence, Integer> map = new HashMap<>();
        for (String token : text.toLowerCase().split("\\s+")) {
            map.put(token, map.getOrDefault(token, 0) + 1);
        }
        return map;
    }



    public double weightedAuthorSourceSimilarity(
            String source1,
            String author1,
            String source2,
            String author2,
            double sourceWeight,
            double authorWeight
    ) {

        double sourceSimilarity = 0.0;
        double authorSimilarity = 0.0;

        if (source1 != null && source2 != null) {
            sourceSimilarity = cosineSimilarity.cosineSimilarity(
                    toVector(source1),
                    toVector(source2)
            );
        }

        if (author1 != null && author2 != null) {
            authorSimilarity = cosineSimilarity.cosineSimilarity(
                    toVector(author1),
                    toVector(author2)
            );
        }

        return (sourceSimilarity * sourceWeight) +
                (authorSimilarity * authorWeight);
    }

    private Map<CharSequence, Integer> toVector(String text) {
        Map<CharSequence, Integer> map = new HashMap<>();
        if (text == null || text.isBlank()) return map;

        for (String token : text.toLowerCase().split("\\s+")) {
            map.put(token, map.getOrDefault(token, 0) + 1);
        }
        return map;
    }
}