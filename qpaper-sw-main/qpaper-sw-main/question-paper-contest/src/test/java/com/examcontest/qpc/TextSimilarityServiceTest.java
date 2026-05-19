package com.examcontest.qpc;

import com.examcontest.qpc.config.TextSimilarityUtil;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

class TextSimilarityUtilTest {

    private static final double COSINE_THRESHOLD = 0.8;

    private final TextSimilarityUtil util = new TextSimilarityUtil();

    @Test
    void similarity_context_vs_cosine_report_100_cases() {

        List<TestCase> testCases = buildDataset(); // ~100 cases

        printHeader();

        int TP = 0, FP = 0, TN = 0, FN = 0;

        for (TestCase tc : testCases) {

            double similarity = util.calculateTextSimilarity(tc.text1, tc.text2);
            boolean cosineMatch = similarity >= COSINE_THRESHOLD;

            // Confusion matrix
            if (tc.contextMatch && cosineMatch) TP++;
            else if (!tc.contextMatch && cosineMatch) FP++;
            else if (!tc.contextMatch) TN++;
            else FN++;

            printRow(tc.text1, tc.text2, tc.contextMatch, similarity, cosineMatch);
        }

        printMetrics(TP, FP, TN, FN, testCases.size());
    }

    // ───────────────────────────────────────────────────────────────
    // Dataset builder (100+ deterministic cases)
    // ───────────────────────────────────────────────────────────────

    private List<TestCase> buildDataset() {

        List<String> baseReasons = List.of(
                "The key answer states B but according to the latest RBI report the answer should be C",
                "As per RBI guidelines the correct answer differs from the official key",
                "The answer key conflicts with updated RBI documentation",
                "RBI circulars suggest a different correct option than the answer key",
                "Recent RBI publications contradict the marked answer"
        );

        List<String> positiveVariants = List.of(
                "According to the RBI report the correct option should be C",
                "RBI documentation supports a different answer than the key",
                "The answer key appears outdated as per RBI sources",
                "RBI guidelines contradict the official answer",
                "Latest RBI data indicates an alternate correct option"
        );

        List<String> negativeVariants = List.of(
                "The question is ambiguous and poorly framed",
                "Multiple options appear to be correct",
                "There is a calculation error in option B",
                "The syllabus does not cover this topic",
                "The question contains factual inaccuracies"
        );

        List<TestCase> cases = new ArrayList<>();
        AtomicInteger counter = new AtomicInteger();

        // Positive (contextMatch = true)
        for (String base : baseReasons) {
            for (String variant : positiveVariants) {
                cases.add(new TestCase(base, variant, true));
                counter.incrementAndGet();
            }
        }

        // Negative (contextMatch = false)
        for (String base : baseReasons) {
            for (String variant : negativeVariants) {
                cases.add(new TestCase(base, variant, false));
                counter.incrementAndGet();
            }
        }

        // Expand deterministically to ~100
//        while (cases.size() < 100) {
//            TestCase seed = cases.get(cases.size() % cases.size());
//            cases.add(seed);
//        }

        return cases;
    }

    // ───────────────────────────────────────────────────────────────
    // Printing
    // ───────────────────────────────────────────────────────────────

    private void printHeader() {
        System.out.println();
        System.out.println("----------------------------------------------------------------------------------------------------------------------------------------------------------------");
        System.out.printf(
                "| %-40s | %-40s | %-14s | %-10s | %-12s |%n",
                "Text 1",
                "Text 2",
                "Context Match",
                "Similarity",
                "Cosine Match"
        );
        System.out.println("----------------------------------------------------------------------------------------------------------------------------------------------------------------");
    }

    private void printRow(
            String text1,
            String text2,
            boolean contextMatch,
            double similarity,
            boolean cosineMatch) {

        System.out.printf(
                Locale.US,
                "| %-40.40s | %-40.40s | %-14s | %-10.4f | %-12s |%n",
                text1,
                text2,
                contextMatch,
                similarity,
                cosineMatch
        );
    }

    private void printMetrics(int TP, int FP, int TN, int FN, int total) {

        double accuracy = (double) (TP + TN) / total;
        double precision = TP + FP == 0 ? 0 : (double) TP / (TP + FP);
        double recall = TP + FN == 0 ? 0 : (double) TP / (TP + FN);
        double f1 = precision + recall == 0 ? 0 : 2 * precision * recall / (precision + recall);

        System.out.println("\n==================== METRICS ====================");
        System.out.println("Total Samples : " + total);
        System.out.println("TP            : " + TP);
        System.out.println("FP            : " + FP);
        System.out.println("TN            : " + TN);
        System.out.println("FN            : " + FN);
        System.out.printf("Accuracy      : %.4f%n", accuracy);
        System.out.printf("Precision     : %.4f%n", precision);
        System.out.printf("Recall        : %.4f%n", recall);
        System.out.printf("F1 Score      : %.4f%n", f1);
        System.out.println("===============================================");
    }




    // ───────────────────────────────────────────────────────────────
    // TestCase holder
    // ───────────────────────────────────────────────────────────────

    private static class TestCase {
        final String text1;
        final String text2;
        final boolean contextMatch;

        TestCase(String text1, String text2, boolean contextMatch) {
            this.text1 = text1;
            this.text2 = text2;
            this.contextMatch = contextMatch;
        }
    }



}
