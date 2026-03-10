import java.util.*;

public class FinancialTransactionAnalyzer {

    static class Transaction {
        int id;
        int amount;
        String merchant;
        String account;
        long timestamp;

        Transaction(int id, int amount, String merchant, String account, long timestamp) {
            this.id = id;
            this.amount = amount;
            this.merchant = merchant;
            this.account = account;
            this.timestamp = timestamp;
        }

        public String toString() {
            return "id:" + id;
        }
    }

    private final List<Transaction> transactions = new ArrayList<>();

    public void addTransaction(Transaction t) {
        transactions.add(t);
    }

    public List<List<Transaction>> findTwoSum(int target) {
        Map<Integer, Transaction> map = new HashMap<>();
        List<List<Transaction>> result = new ArrayList<>();

        for (Transaction t : transactions) {
            int complement = target - t.amount;
            if (map.containsKey(complement)) {
                result.add(Arrays.asList(map.get(complement), t));
            }
            map.put(t.amount, t);
        }
        return result;
    }

    public List<List<Transaction>> findTwoSumWithWindow(int target, long windowMs) {
        List<List<Transaction>> result = new ArrayList<>();
        Map<Integer, List<Transaction>> amountMap = new HashMap<>();

        for (Transaction t : transactions) {
            int complement = target - t.amount;
            List<Transaction> candidates = amountMap.get(complement);
            if (candidates != null) {
                for (Transaction c : candidates) {
                    if (Math.abs(t.timestamp - c.timestamp) <= windowMs) {
                        result.add(Arrays.asList(c, t));
                    }
                }
            }
            amountMap.computeIfAbsent(t.amount, k -> new ArrayList<>()).add(t);
        }
        return result;
    }

    public List<List<Transaction>> findKSum(int k, int target) {
        List<List<Transaction>> result = new ArrayList<>();
        kSumHelper(0, k, target, new ArrayList<>(), result);
        return result;
    }

    private void kSumHelper(int start, int k, int target,
                            List<Transaction> current,
                            List<List<Transaction>> result) {
        if (k == 0 && target == 0) {
            result.add(new ArrayList<>(current));
            return;
        }
        if (k == 0 || start >= transactions.size()) return;

        for (int i = start; i < transactions.size(); i++) {
            Transaction t = transactions.get(i);
            current.add(t);
            kSumHelper(i + 1, k - 1, target - t.amount, current, result);
            current.remove(current.size() - 1);
        }
    }

    public List<String> detectDuplicates() {
        Map<String, Map<Integer, Set<String>>> map = new HashMap<>();
        List<String> result = new ArrayList<>();

        for (Transaction t : transactions) {
            map
              .computeIfAbsent(t.merchant, k -> new HashMap<>())
              .computeIfAbsent(t.amount, k -> new HashSet<>())
              .add(t.account);
        }

        for (String merchant : map.keySet()) {
            for (Map.Entry<Integer, Set<String>> e : map.get(merchant).entrySet()) {
                if (e.getValue().size() > 1) {
                    result.add("{amount:" + e.getKey() +
                               ", merchant:\"" + merchant +
                               "\", accounts:" + e.getValue() + "}");
                }
            }
        }
        return result;
    }

    public static void main(String[] args) {
        FinancialTransactionAnalyzer fta = new FinancialTransactionAnalyzer();

        long base = System.currentTimeMillis();

        fta.addTransaction(new Transaction(1, 500, "Store A", "acc1", base));
        fta.addTransaction(new Transaction(2, 300, "Store B", "acc2", base + 900000));
        fta.addTransaction(new Transaction(3, 200, "Store C", "acc3", base + 1800000));
        fta.addTransaction(new Transaction(4, 500, "Store A", "acc2", base + 2000000));

        System.out.println("Two-Sum → " + fta.findTwoSum(500));
        System.out.println("Two-Sum (1hr window) → " +
                fta.findTwoSumWithWindow(500, 3600000));
        System.out.println("K-Sum → " + fta.findKSum(3, 1000));
        System.out.println("Duplicates → " + fta.detectDuplicates());
    }
}