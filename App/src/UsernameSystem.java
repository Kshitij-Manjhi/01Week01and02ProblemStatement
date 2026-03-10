import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class UsernameSystem {

    private final ConcurrentHashMap<String, Integer> users = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, AtomicInteger> attempts = new ConcurrentHashMap<>();

    private final Random random = new Random();

    public void registerUser(String username, int userId) {
        users.put(username.toLowerCase(), userId);
    }

    public boolean checkAvailability(String username) {
        username = username.toLowerCase();
        attempts.computeIfAbsent(username, k -> new AtomicInteger(0)).incrementAndGet();
        return !users.containsKey(username);
    }

    public List<String> suggestAlternatives(String username) {
        username = username.toLowerCase();
        List<String> suggestions = new ArrayList<>();

        for (int i = 1; i <= 5; i++) {
            String candidate = username + i;
            if (!users.containsKey(candidate)) suggestions.add(candidate);
        }

        if (username.contains("_")) {
            String candidate = username.replace("_", ".");
            if (!users.containsKey(candidate)) suggestions.add(candidate);
        }

        for (int i = 0; i < 3; i++) {
            String candidate = username + (100 + random.nextInt(900));
            if (!users.containsKey(candidate)) suggestions.add(candidate);
        }

        return suggestions;
    }

    public String getMostAttempted() {
        String maxUser = null;
        int max = 0;

        for (Map.Entry<String, AtomicInteger> entry : attempts.entrySet()) {
            int count = entry.getValue().get();
            if (count > max) {
                max = count;
                maxUser = entry.getKey();
            }
        }

        return maxUser + " (" + max + " attempts)";
    }

    public static void main(String[] args) {
        UsernameSystem system = new UsernameSystem();

        system.registerUser("john_doe", 1);
        system.registerUser("admin", 2);

        System.out.println(system.checkAvailability("john_doe"));
        System.out.println(system.checkAvailability("jane_smith"));

        System.out.println(system.suggestAlternatives("john_doe"));
        System.out.println(system.getMostAttempted());
    }
}