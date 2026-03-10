import java.util.*;
import java.util.concurrent.*;

public class DNSCache {

    private static class DNSEntry {
        String domain;
        String ipAddress;
        long expiryTime;

        DNSEntry(String domain, String ipAddress, long ttlSeconds) {
            this.domain = domain;
            this.ipAddress = ipAddress;
            this.expiryTime = System.currentTimeMillis() + ttlSeconds * 1000;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiryTime;
        }
    }

    private final int capacity;

    private final Map<String, DNSEntry> cache;

    private long hits = 0;
    private long misses = 0;
    private long totalLookupTimeNs = 0;

    public DNSCache(int capacity) {
        this.capacity = capacity;

        this.cache = Collections.synchronizedMap(
            new LinkedHashMap<String, DNSEntry>(capacity, 0.75f, true) {
                protected boolean removeEldestEntry(Map.Entry<String, DNSEntry> eldest) {
                    return size() > DNSCache.this.capacity;
                }
            }
        );

        startCleanupThread();
    }

    public String resolve(String domain) {
        long start = System.nanoTime();

        DNSEntry entry = cache.get(domain);

        if (entry != null && !entry.isExpired()) {
            hits++;
            totalLookupTimeNs += (System.nanoTime() - start);
            return "Cache HIT → " + entry.ipAddress;
        }

        if (entry != null && entry.isExpired()) {
            cache.remove(domain);
        }

        misses++;

        String ip = queryUpstreamDNS(domain);
        long ttl = 300;

        cache.put(domain, new DNSEntry(domain, ip, ttl));

        totalLookupTimeNs += (System.nanoTime() - start);
        return "Cache MISS → Query upstream → " + ip + " (TTL: " + ttl + "s)";
    }

    private String queryUpstreamDNS(String domain) {
        try { Thread.sleep(50); } catch (InterruptedException ignored) {}
        return "172.217." + new Random().nextInt(256) + "." + new Random().nextInt(256);
    }

    private void startCleanupThread() {
        Thread cleaner = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(5000);
                    synchronized (cache) {
                        Iterator<Map.Entry<String, DNSEntry>> it = cache.entrySet().iterator();
                        while (it.hasNext()) {
                            if (it.next().getValue().isExpired()) {
                                it.remove();
                            }
                        }
                    }
                } catch (InterruptedException ignored) {}
            }
        });
        cleaner.setDaemon(true);
        cleaner.start();
    }

    public String getCacheStats() {
        long total = hits + misses;
        double hitRate = total == 0 ? 0 : (hits * 100.0 / total);
        double avgMs = total == 0 ? 0 : (totalLookupTimeNs / 1_000_000.0 / total);

        return String.format("Hit Rate: %.1f%%, Avg Lookup Time: %.3fms", hitRate, avgMs);
    }

    public static void main(String[] args) throws InterruptedException {
        DNSCache dnsCache = new DNSCache(5);

        System.out.println(dnsCache.resolve("google.com"));
        System.out.println(dnsCache.resolve("google.com"));

        Thread.sleep(1000);

        System.out.println(dnsCache.getCacheStats());
    }
}