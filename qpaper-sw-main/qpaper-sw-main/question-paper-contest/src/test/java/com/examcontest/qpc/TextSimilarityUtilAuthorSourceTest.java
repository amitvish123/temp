package com.examcontest.qpc;

import com.examcontest.qpc.config.TextSimilarityUtil;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.List;

class TextSimilarityUtilAuthorSourceTest {

    private static final double SOURCE_WEIGHT = 0.5;
    private static final double AUTHOR_WEIGHT = 0.5;
    private static final double THRESHOLD = 0.8;

    private final TextSimilarityUtil util = new TextSimilarityUtil();

    @Test
    void author_source_similarity_report() {

        List<TestCase> cases = buildDataset();

        int TP = 0, FP = 0, TN = 0, FN = 0;

        printHeader();

        for (TestCase tc : cases) {

            double score = util.weightedAuthorSourceSimilarity(
                    tc.source1,
                    tc.author1,
                    tc.source2,
                    tc.author2,
                    SOURCE_WEIGHT,
                    AUTHOR_WEIGHT
            );

            boolean cosineMatch = score >= THRESHOLD;

            if (tc.contextMatch && cosineMatch) TP++;
            else if (!tc.contextMatch && cosineMatch) FP++;
            else if (!tc.contextMatch) TN++;
            else FN++;

            printRow(tc, score, cosineMatch);
        }

        printMetrics(TP, FP, TN, FN, cases.size());
    }

    // ───────────────────────────────────────────────────────────────
    // Dataset (20+ realistic permutations)
    // ───────────────────────────────────────────────────────────────

    private List<TestCase> buildDataset() {
        return List.of(

                // ───── RBI / Economy: Same source & author (spelling / formatting noise) ─────
                tc("RBI Annual Report 2023", "Reserve Bank of India",
                        "RBI Anual Report 2023", "Reseve Bank of India", true),

                tc("RBI Annual Report-2023", "RBI",
                        "RBI Annual Report 2023", "Reserve Bank India", true),

                tc("RBI Financial Stability Report", "RBI",
                        "Financial Stability Report RBI", "Reserve Bank of India", true),

                tc("RBI monetary policy statement", "RBI MPC",
                        "RBI monetary policy statment", "RBI Monetary Policy Committee", true),

                tc("RBI press release", "Reserve Bank of India",
                        "RBI press releese", "Reserve Bank India", true),

                // ───── RBI circulars / banking regulation ─────
                tc("RBI circular on banking regulation", "RBI Dept Banking",
                        "RBI circular banking regulation", "RBI Dept. of Banking", true),

                tc("RBI master circular NBFC", "RBI",
                        "RBI master circular on NBFC", "Reserve Bank of India", true),

                tc("RBI guidelines on priority sector lending", "RBI",
                        "Priority sector lending RBI guidelines", "RBI", true),

                // ───── Economy books (same book, formatting changes) ─────
                tc("Indian Economy by Ramesh Singh", "Ramesh Singh",
                        "Indian Economy - Ramesh Singh", "Ramesh Sing", true),

                tc("Indian Economy NCERT Class 12", "NCERT",
                        "NCERT Economics Class XII", "NCERT", true),

                tc("Economic Survey 2022", "Ministry of Finance",
                        "Economic Survey 2022-23", "Ministry Finance", true),

                // ───── Polity (Laxmikanth) ─────
                tc("Indian Polity by M Laxmikanth", "M Laxmikanth",
                        "Indian Polity - Laxmikant", "Laxmikanth", true),

                tc("Polity NCERT Class 11", "NCERT",
                        "NCERT Political Science Class XI", "NCERT", true),

                // ───── Geography (GC Leong, NCERT) ─────
                tc("Certificate Physical Geography", "G C Leong",
                        "Physical Geography GC Leong", "G.C. Leong", true),

                tc("NCERT Geography Class 11 Physical", "NCERT",
                        "Geography NCERT XI Physical", "NCERT", true),

                // ───── History (Spectrum, NCERT) ─────
                tc("Modern India Spectrum", "Spectrum",
                        "A Brief History of Modern India", "Spectrum", true),

                tc("NCERT Modern History Class 12", "NCERT",
                        "NCERT History Class XII Modern India", "NCERT", true),

                // ───── Environment (Shankar IAS) ─────
                tc("Environment by Shankar IAS", "Shankar IAS Academy",
                        "Environment Shankar IAS", "Shankar IAS", true),

                tc("Environment Current Affairs", "Shankar IAS",
                        "Shankar IAS Environment Notes", "Shankar IAS Academy", true),

                // ───── Borderline: conceptually same, lexically weak ─────
                tc("Indian Economy Notes", "Coaching Institute",
                        "Economic concepts for UPSC", "Institute Notes", true),

                tc("Banking Awareness Notes", "UPSC Notes",
                        "Banking regulation material", "UPSC Study Material", true),

                tc("Monetary policy RBI", "RBI MPC",
                        "Policy statement on interest rates", "RBI Committee", true),

                // ───── Clear non-matches (different domains) ─────
                tc("NCERT Physics Class 11", "NCERT",
                        "RBI Annual Report 2023", "Reserve Bank of India", false),

                tc("Ethics Case Studies", "Lexicon",
                        "RBI monetary policy", "RBI MPC", false),

                tc("UPSC Polity Notes", "Laxmikanth",
                        "RBI circular", "RBI", false),

                tc("Geography Notes", "G C Leong",
                        "RBI press release", "Reserve Bank of India", false),

                tc("Modern History Notes", "Spectrum",
                        "RBI Banking Regulation", "RBI", false),

                // ───── Strong negatives (completely unrelated) ─────
                tc("Physics NCERT Class 12", "NCERT",
                        "Indian Economy Ramesh Singh", "Ramesh Singh", false),

                tc("Chemistry NCERT Organic", "NCERT",
                        "RBI Financial Stability Report", "RBI", false),

                tc("Biology NCERT Class 11", "NCERT",
                        "Economic Survey 2022", "Ministry of Finance", false),

                tc("Optional Sociology Notes", "UPSC Optional",
                        "RBI monetary policy statement", "RBI MPC", false),

                tc("Optional Anthropology Notes", "Coaching Material",
                        "RBI Annual Report", "Reserve Bank of India", false),

                // ───── Mixed current affairs vs static books ─────
                tc("Indian Economy Current Affairs", "Newspaper",
                        "Indian Economy by Ramesh Singh", "Ramesh Singh", false),

                tc("Environment Current Affairs", "Newspaper",
                        "Environment by Shankar IAS", "Shankar IAS", false),

                tc("Polity Current Affairs", "Magazine",
                        "Indian Polity by Laxmikanth", "Laxmikanth", false),

                // ───── Extra UPSC-style negatives ─────
                tc("Answer Writing Practice", "Forum IAS",
                        "RBI press release", "Reserve Bank of India", false),

                tc("Daily Current Affairs", "Vision IAS",
                        "Economic Survey 2022", "Ministry of Finance", false),

                tc("Essay Notes", "Coaching Institute",
                        "RBI Financial Stability Report", "RBI", false),

                tc("Daily Current Affairs", "Vision IAS",
                        "Economic Affairs 2022", "Ministry of Finance", false),

                tc("US embassy report 2023", "pearson publishers",
                        "RBI Financial Stability Report", "RBI", false)
        );

    }

    // ───────────────────────────────────────────────────────────────
    // Printing
    // ───────────────────────────────────────────────────────────────

    private void printHeader() {
        System.out.println();
        System.out.println("----------------------------------------------------------------------------------------------------------------------------------------------------------------");
        System.out.printf(
                "| %-30s | %-22s | %-30s | %-22s | %-8s | %-8s |%n",
                "Source 1",
                "Author 1",
                "Source 2",
                "Author 2",
                "Score",
                "Context match",
                "match"
        );
        System.out.println("----------------------------------------------------------------------------------------------------------------------------------------------------------------");
    }

    private void printRow(TestCase tc, double score, boolean match) {
        System.out.printf(
                Locale.US,
                "| %-30.30s | %-22.22s | %-30.30s | %-22.22s | %-8.4f | %-8s | %-8s |%n",
                tc.source1,
                tc.author1,
                tc.source2,
                tc.author2,
                score,
                tc.contextMatch,
                match
        );
    }

//    private void printMetrics(int TP, int FP, int TN, int FN, int total) {
//        double accuracy = (double) (TP + TN) / total;
//
//        System.out.println("\n==================== METRICS ====================");
//        System.out.println("Total Samples : " + total);
//        System.out.println("TP            : " + TP);
//        System.out.println("FP            : " + FP);
//        System.out.println("TN            : " + TN);
//        System.out.println("FN            : " + FN);
//        System.out.printf("Accuracy      : %.4f%n", accuracy);
//        System.out.println("===============================================");
//    }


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
    // Helper
    // ───────────────────────────────────────────────────────────────

    private static TestCase tc(
            String s1, String a1,
            String s2, String a2,
            boolean contextMatch) {

        return new TestCase(s1, a1, s2, a2, contextMatch);
    }

    private static class TestCase {
        final String source1;
        final String author1;
        final String source2;
        final String author2;
        final boolean contextMatch;

        TestCase(String s1, String a1, String s2, String a2, boolean contextMatch) {
            this.source1 = s1;
            this.author1 = a1;
            this.source2 = s2;
            this.author2 = a2;
            this.contextMatch = contextMatch;
        }
    }
}
