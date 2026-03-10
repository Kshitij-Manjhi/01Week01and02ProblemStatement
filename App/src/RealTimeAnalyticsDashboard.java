import java.util.*;
import java.util.concurrent.*;

public class RealTimeAnalyticsDashboard {

    private final ConcurrentHashMap<String, Long> pageViews = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, Set<String>> uniqueVisitors = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, Long> trafficSources = new ConcurrentHashMap<>();

    public void processEvent(String url, String userId, String source) {
        pageViews.merge(url, 1L, Long::sum);

        uniqueVisitors
                .computeIfAbsent(url, k -> ConcurrentHashMap.newKeySet())
                .add(userId);

        trafficSources.merge(source.toLowerCase(), 1L, Long::sum);
    }

    public String getDashboard() {
        StringBuilder sb = new StringBuilder();

        sb.append("Top Pages:\n");

        PriorityQueue<Map.Entry<String, Long>> pq =
                new PriorityQueue<>(Map.Entry.comparingByValue());

        for (Map.Entry<String, Long> e : pageViews.entrySet()) {
            pq.offer(e);
            if (pq.size() > 10) pq.poll();
        }

        List<Map.Entry<String, Long>> topPages = new ArrayList<>();
        while (!pq.isEmpty()) topPages.add(pq.poll());
        Collections.reverse(topPages);

        int rank = 1;
        for (Map.Entry<String, Long> e : topPages) {
            String url = e.getKey();
            long views = e.getValue();
            int unique = uniqueVisitors.getOrDefault(url, Collections.emptySet()).size();

            sb.append(rank++)
              .append(". ")
              .append(url)
              .append(" - ")
              .append(views)
              .append(" views (")
              .append(unique)
              .append(" unique)\n");
        }

        sb.append("\nTraffic Sources:\n");

        long total = trafficSources.values().stream().mapToLong(Long::longValue).sum();

        for (Map.Entry<String, Long> e : trafficSources.entrySet()) {
            double percent = total == 0 ? 0 : (e.getValue() * 100.0 / total);
            sb.append(capitalize(e.getKey()))
              .append(": ")
              .append(String.format("%.1f%%", percent))
              .append("\n");
        }

        return sb.toString();
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0,1).toUpperCase() + s.substring(1);
    }

    public void startAutoDashboard() {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(() -> {
            System.out.println("===== DASHBOARD =====");
            System.out.println(getDashboard());
        }, 0, 5, TimeUnit.SECONDS);
    }

    public static void main(String[] args) throws InterruptedException {
        RealTimeAnalyticsDashboard dashboard = new RealTimeAnalyticsDashboard();

        dashboard.startAutoDashboard();

        dashboard.processEvent("/article/breaking-news", "user_123", "google");
        dashboard.processEvent("/article/breaking-news", "user_456", "facebook");
        dashboard.processEvent("/sports/championship", "user_789", "google");
        dashboard.processEvent("/article/breaking-news", "user_123", "direct");

        Thread.sleep(15000);
        System.exit(0);
    }
}