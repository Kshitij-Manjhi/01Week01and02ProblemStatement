import java.util.*;

public class PlagiarismDetector {

    private static final int N = 5; // n-gram size

    // ngram -> set of document IDs
    private final Map<String, Set<String>> index = new HashMap<>();

    // documentId -> total ngram count
    private final Map<String, Integer> docGramCount = new HashMap<>();

    // Add document to database
    public void addDocument(String documentId, String text) {
        List<String> grams = extractNGrams(text);
        docGramCount.put(documentId, grams.size());

        for (String gram : grams) {
            index.computeIfAbsent(gram, k -> new HashSet<>()).add(documentId);
        }
    }

    // Analyze document for plagiarism
    public void analyzeDocument(String documentId, String text) {
        List<String> grams = extractNGrams(text);
        int totalGrams = grams.size();

        Map<String, Integer> matchCounts = new HashMap<>();

        for (String gram : grams) {
            Set<String> docs = index.get(gram);
            if (docs == null) continue;

            for (String doc : docs) {
                if (doc.equals(documentId)) continue;
                matchCounts.put(doc, matchCounts.getOrDefault(doc, 0) + 1);
            }
        }

        System.out.println("Extracted " + totalGrams + " n-grams");

        for (Map.Entry<String, Integer> e : matchCounts.entrySet()) {
            String otherDoc = e.getKey();
            int matches = e.getValue();
            int otherTotal = docGramCount.getOrDefault(otherDoc, 1);

            double similarity = (matches * 100.0) / Math.max(totalGrams, otherTotal);

            System.out.printf("Found %d matching n-grams with \"%s\"%n", matches, otherDoc);
            System.out.printf("Similarity: %.1f%% %s%n",
                    similarity,
                    similarity >= 60 ? "(PLAGIARISM DETECTED)" :
                    similarity >= 15 ? "(suspicious)" : "(low)"
            );
        }
    }

    // Extract n-grams
    private List<String> extractNGrams(String text) {
        String cleaned = text.toLowerCase().replaceAll("[^a-z0-9 ]", " ");
        String[] words = cleaned.trim().split("\\s+");

        List<String> grams = new ArrayList<>();
        for (int i = 0; i <= words.length - N; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < N; j++) {
                sb.append(words[i + j]).append(" ");
            }
            grams.add(sb.toString().trim());
        }
        return grams;
    }

    // Demo
    public static void main(String[] args) {
        PlagiarismDetector detector = new PlagiarismDetector();

        detector.addDocument("essay_089.txt",
                "Artificial intelligence is transforming the modern world with automation and data.");

        detector.addDocument("essay_092.txt",
                "Artificial intelligence is transforming the modern world with automation and data driven systems.");

        String newEssay = "Artificial intelligence is transforming the modern world with automation and data driven tools.";

        detector.analyzeDocument("essay_123.txt", newEssay);
    }
}