import java.util.*;

public class AutocompleteSystem {

    static class TrieNode {
        Map<Character, TrieNode> children = new HashMap<>();
        Map<String, Integer> topQueries = new HashMap<>();
        boolean isEnd;
    }

    private final TrieNode root = new TrieNode();
    private final Map<String, Integer> frequencyMap = new HashMap<>();
    private final int TOP_K = 10;

    public void updateFrequency(String query) {
        int freq = frequencyMap.getOrDefault(query, 0) + 1;
        frequencyMap.put(query, freq);
        insertIntoTrie(query, freq);
    }

    private void insertIntoTrie(String query, int freq) {
        TrieNode node = root;
        for (char c : query.toCharArray()) {
            node = node.children.computeIfAbsent(c, k -> new TrieNode());
            node.topQueries.put(query, freq);
            if (node.topQueries.size() > 50) trimTopQueries(node);
        }
        node.isEnd = true;
    }

    private void trimTopQueries(TrieNode node) {
        PriorityQueue<Map.Entry<String, Integer>> pq =
                new PriorityQueue<>(Map.Entry.comparingByValue());

        for (Map.Entry<String, Integer> e : node.topQueries.entrySet()) {
            pq.offer(e);
            if (pq.size() > TOP_K) pq.poll();
        }

        Map<String, Integer> newTop = new HashMap<>();
        while (!pq.isEmpty()) {
            Map.Entry<String, Integer> e = pq.poll();
            newTop.put(e.getKey(), e.getValue());
        }
        node.topQueries = newTop;
    }

    public List<String> search(String prefix) {
        TrieNode node = root;
        for (char c : prefix.toCharArray()) {
            node = node.children.get(c);
            if (node == null) return Collections.emptyList();
        }

        PriorityQueue<Map.Entry<String, Integer>> pq =
                new PriorityQueue<>((a, b) -> b.getValue() - a.getValue());

        pq.addAll(node.topQueries.entrySet());

        List<String> results = new ArrayList<>();
        int count = 0;
        while (!pq.isEmpty() && count < TOP_K) {
            Map.Entry<String, Integer> e = pq.poll();
            results.add(e.getKey() + " (" + e.getValue() + " searches)");
            count++;
        }
        return results;
    }

    public List<String> suggestCorrections(String word) {
        List<String> suggestions = new ArrayList<>();
        for (String q : frequencyMap.keySet()) {
            if (editDistanceOne(word, q)) suggestions.add(q);
            if (suggestions.size() >= TOP_K) break;
        }
        return suggestions;
    }

    private boolean editDistanceOne(String a, String b) {
        int la = a.length(), lb = b.length();
        if (Math.abs(la - lb) > 1) return false;

        int i = 0, j = 0, edits = 0;
        while (i < la && j < lb) {
            if (a.charAt(i) == b.charAt(j)) {
                i++; j++;
            } else {
                if (++edits > 1) return false;
                if (la > lb) i++;
                else if (la < lb) j++;
                else { i++; j++; }
            }
        }
        return true;
    }

    public static void main(String[] args) {
        AutocompleteSystem ac = new AutocompleteSystem();

        ac.updateFrequency("java tutorial");
        ac.updateFrequency("javascript");
        ac.updateFrequency("java download");
        ac.updateFrequency("java tutorial");
        ac.updateFrequency("java 21 features");
        ac.updateFrequency("java 21 features");
        ac.updateFrequency("java 21 features");

        System.out.println("search(\"jav\") →");
        List<String> results = ac.search("jav");
        for (int i = 0; i < results.size(); i++) {
            System.out.println((i + 1) + ". " + results.get(i));
        }

        System.out.println("\nCorrections for 'jvaa': " + ac.suggestCorrections("jvaa"));
    }
}