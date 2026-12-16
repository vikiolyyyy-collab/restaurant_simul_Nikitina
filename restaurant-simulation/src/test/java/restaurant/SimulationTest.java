package restaurant;

import java.util.concurrent.TimeUnit;

public class SimulationTest {
    public static void main(String[] args) throws InterruptedException {
        check(false);
        check(true);
        System.out.println("Все проверки пройдены");
    }

    private static void check(boolean manual) throws InterruptedException {
        Restaurant restaurant = new Restaurant(new SimulationConfig(4, 3, 1, 1, 1, 1, 20, 40, manual ? 60 : 1));
        restaurant.start();
        long start = System.nanoTime();
        while (restaurant.state() != Restaurant.State.CLOSED) {
            require(restaurant.queuedOrders() <= 1, "Переполнение очереди");
            for (var resource : restaurant.kitchen().snapshot()) {
                require(resource.inUse() <= resource.capacity(), "Превышение вместимости оборудования");
                require(resource.peak() <= resource.capacity(), "Превышение пикового значения");
            }
            if (manual && System.nanoTime() - start > 100_000_000L) restaurant.close();
            if (System.nanoTime() - start > TimeUnit.SECONDS.toNanos(45)) throw new AssertionError("Тайм-аут");
            Thread.sleep(25);
        }
        require(restaurant.awaitClosed(1, TimeUnit.SECONDS), "Потоки не завершились");
        var snapshot = restaurant.statistics().snapshot();
        require(snapshot.accepted() > 0, "Нет принятых заказов");
        require(snapshot.accepted() == snapshot.completed(), "Есть незавершённые заказы");
        require(restaurant.queuedOrders() == 0, "Очередь не пуста");
        System.out.println((manual ? "Ручное" : "Автоматическое") + " закрытие: " + snapshot.completed() + " заказов");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
