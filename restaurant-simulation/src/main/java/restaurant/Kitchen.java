package restaurant;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class Kitchen {
    private final Map<Dish.Equipment, Resource> resources = new EnumMap<>(Dish.Equipment.class);

    Kitchen(SimulationConfig config) {
        resources.put(Dish.Equipment.STOVE, new Resource(config.stoves()));
        resources.put(Dish.Equipment.OVEN, new Resource(config.ovens()));
        resources.put(Dish.Equipment.GRILL, new Resource(config.grills()));
    }

    void prepare(Dish dish, Consumer<String> status) throws InterruptedException {
        Resource resource = resources.get(dish.equipment);
        status.accept("Ожидает: " + dish.equipment.title);
        resource.permits.acquire();
        long start = System.nanoTime();
        int inUse = resource.inUse.incrementAndGet();
        resource.peak.accumulateAndGet(inUse, Math::max);
        try {
            status.accept("Готовит: " + dish.title);
            Thread.sleep(dish.timeMs);
        } finally {
            resource.busyNanos.addAndGet(System.nanoTime() - start);
            resource.inUse.decrementAndGet();
            resource.permits.release();
        }
    }

    public record EquipmentState(String name, int capacity, int inUse, int peak, long busyNanos) {}

    public java.util.List<EquipmentState> snapshot() {
        return resources.entrySet().stream().map(entry -> {
            Resource r = entry.getValue();
            return new EquipmentState(entry.getKey().title, r.capacity, r.inUse.get(),
                    r.peak.get(), r.busyNanos.get());
        }).toList();
    }

    private static class Resource {
        final int capacity;
        final Semaphore permits;
        final AtomicInteger inUse = new AtomicInteger();
        final AtomicInteger peak = new AtomicInteger();
        final AtomicLong busyNanos = new AtomicLong();

        Resource(int capacity) {
            this.capacity = capacity;
            permits = new Semaphore(capacity, true);
        }
    }
}
