
public class ParkingLotOpenAddressing {

    enum Status { EMPTY, OCCUPIED, DELETED }

    static class Spot {
        String licensePlate;
        long entryTime;
        Status status = Status.EMPTY;
    }

    private final Spot[] table;
    private final int capacity;
    private int size = 0;

    private long totalProbes = 0;
    private long totalParks = 0;

    public ParkingLotOpenAddressing(int capacity) {
        this.capacity = capacity;
        this.table = new Spot[capacity];
        for (int i = 0; i < capacity; i++) table[i] = new Spot();
    }

    private int hash(String plate) {
        int h = 0;
        for (char c : plate.toCharArray()) h = 31 * h + c;
        return Math.abs(h) % capacity;
    }

    public String parkVehicle(String plate) {
        if (size >= capacity) return "Parking Full";

        int index = hash(plate);
        int probes = 0;

        while (probes < capacity) {
            Spot spot = table[index];

            if (spot.status == Status.EMPTY || spot.status == Status.DELETED) {
                spot.licensePlate = plate;
                spot.entryTime = System.currentTimeMillis();
                spot.status = Status.OCCUPIED;
                size++;
                totalProbes += probes;
                totalParks++;
                return "Assigned spot #" + index + " (" + probes + " probes)";
            }

            index = (index + 1) % capacity;
            probes++;
        }

        return "Parking Full";
    }

    public String exitVehicle(String plate) {
        int index = hash(plate);
        int probes = 0;

        while (probes < capacity) {
            Spot spot = table[index];

            if (spot.status == Status.EMPTY) break;

            if (spot.status == Status.OCCUPIED && plate.equals(spot.licensePlate)) {
                long durationMs = System.currentTimeMillis() - spot.entryTime;
                spot.status = Status.DELETED;
                size--;

                double hours = durationMs / 3600000.0;
                double fee = Math.ceil(hours * 5 * 100) / 100.0;

                return "Spot #" + index + " freed, Duration: " +
                        formatDuration(durationMs) + ", Fee: $" + fee;
            }

            index = (index + 1) % capacity;
            probes++;
        }

        return "Vehicle not found";
    }

    private String formatDuration(long ms) {
        long totalMinutes = ms / 60000;
        long hours = totalMinutes / 60;
        long minutes = totalMinutes % 60;
        return hours + "h " + minutes + "m";
    }

    public String getStatistics() {
        double occupancy = (size * 100.0) / capacity;
        double avgProbes = totalParks == 0 ? 0 : (totalProbes * 1.0 / totalParks);

        return String.format("Occupancy: %.1f%%, Avg Probes: %.2f", occupancy, avgProbes);
    }

    public static void main(String[] args) throws InterruptedException {
        ParkingLotOpenAddressing lot = new ParkingLotOpenAddressing(500);

        System.out.println(lot.parkVehicle("ABC-1234"));
        System.out.println(lot.parkVehicle("ABC-1235"));
        System.out.println(lot.parkVehicle("XYZ-9999"));

        Thread.sleep(2000);

        System.out.println(lot.exitVehicle("ABC-1234"));
        System.out.println(lot.getStatistics());
    }
}