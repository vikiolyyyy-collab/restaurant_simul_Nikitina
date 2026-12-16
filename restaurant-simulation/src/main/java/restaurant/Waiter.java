package restaurant;

import java.util.concurrent.ThreadLocalRandom;

final class Waiter implements Runnable {
    private final int id;
    private final Restaurant restaurant;

    Waiter(int id, Restaurant restaurant) {
        this.id = id;
        this.restaurant = restaurant;
    }

    @Override public void run() {
        try {
            while (restaurant.isAccepting()) {
                restaurant.waiterStatus(id, "Принимает заказ");
                var config = restaurant.config();
                long delay = ThreadLocalRandom.current().nextLong(config.minIntervalMs(),
                        (long) config.maxIntervalMs() + 1);
                Thread.sleep(delay);
                if (!restaurant.isAccepting()) break;
                Order order = Order.random(restaurant.nextOrderId());
                restaurant.waiterStatus(id, "Передаёт заказ №" + order.id());
                restaurant.submit(order);
                restaurant.log("Официант " + id + " принял №" + order.id() + ": " + order.description());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            restaurant.waiterStatus(id, "Закончил работу");
        }
    }
}
