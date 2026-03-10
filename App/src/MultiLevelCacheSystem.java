import java.util.*;

public class MultiLevelCacheSystem {

    static class VideoData {
        String videoId;
        String content;

        VideoData(String id, String content) {
            this.videoId = id;
            this.content = content;
        }
    }

    private static final int L1_CAP = 10_000;
    private static final int L2_CAP = 100_000;
    private static final int PROMOTE_THRESHOLD = 3;

    private final Map<String, VideoData> l1 =
            new LinkedHashMap<>(L1_CAP, 0.75f, true) {
                protected boolean removeEldestEntry(Map.Entry<String, VideoData> e) {
                    return size() > L1_CAP;
                }
            };

    private final Map<String, VideoData> l2 =
            new LinkedHashMap<>(L2_CAP, 0.75f, true) {
                protected boolean removeEldestEntry(Map.Entry<String, VideoData> e) {
                    return size() > L2_CAP;
                }
            };

    private final Map<String, VideoData> database = new HashMap<>();

    private final Map<String, Integer> accessCount = new HashMap<>();

    private long l1Hits = 0, l2Hits = 0, l3Hits = 0;
    private long l1Miss = 0, l2Miss = 0;

    public void addToDatabase(String id, String content) {
        database.put(id, new VideoData(id, content));
    }

    public String getVideo(String id) {
        long start = System.nanoTime();

        if (l1.containsKey(id)) {
            l1Hits++;
            return "L1 Cache HIT";
        }
        l1Miss++;

        if (l2.containsKey(id)) {
            l2Hits++;
            incrementAccess(id);
            promoteIfNeeded(id);
            l1.put(id, l2.get(id));
            return "L1 MISS → L2 HIT → Promoted to L1";
        }
        l2Miss++;

        VideoData data = database.get(id);
        if (data != null) {
            l3Hits++;
            incrementAccess(id);
            l2.put(id, data);
            return "L1 MISS → L2 MISS → L3 HIT → Added to L2";
        }

        return "Video Not Found";
    }

    private void incrementAccess(String id) {
        accessCount.put(id, accessCount.getOrDefault(id, 0) + 1);
    }

    private void promoteIfNeeded(String id) {
        if (accessCount.getOrDefault(id, 0) >= PROMOTE_THRESHOLD && l2.containsKey(id)) {
            l1.put(id, l2.get(id));
        }
    }

    public void invalidate(String id) {
        l1.remove(id);
        l2.remove(id);
        database.remove(id);
        accessCount.remove(id);
    }

    public String getStatistics() {
        long total = l1Hits + l2Hits + l3Hits + l1Miss + l2Miss;

        double l1Rate = percent(l1Hits, l1Hits + l1Miss);
        double l2Rate = percent(l2Hits, l2Hits + l2Miss);
        double overallHit = percent(l1Hits + l2Hits + l3Hits, total);

        return String.format(
                "L1: Hit Rate %.1f%%\nL2: Hit Rate %.1f%%\nL3: Accesses %d\nOverall: Hit Rate %.1f%%",
                l1Rate, l2Rate, l3Hits, overallHit
        );
    }

    private double percent(long a, long b) {
        return b == 0 ? 0 : (a * 100.0 / b);
    }

    public static void main(String[] args) {
        MultiLevelCacheSystem cache = new MultiLevelCacheSystem();

        cache.addToDatabase("video_123", "Movie A");
        cache.addToDatabase("video_999", "Movie B");

        System.out.println(cache.getVideo("video_123"));
        System.out.println(cache.getVideo("video_123"));
        System.out.println(cache.getVideo("video_999"));

        System.out.println(cache.getStatistics());
    }
}