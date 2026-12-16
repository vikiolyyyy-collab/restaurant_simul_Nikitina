package restaurant;

final class Cook implements Runnable {
    private final int id;
    private final Restaurant restaurant;

    Cook(int id, Restaurant restaurant) {
        this.id = id;
        this.restaurant = restaurant;
    }

    @Override public void run() {
        try {
            while (true) {
                restaurant.cookStatus(id, "Свободен");
                Order order = restaurant.take();
                if (order == Order.STOP) break;
                long start = System.nanoTime();
                restaurant.log("Повар " + id + " начал заказ №" + order.id());
                for (Dish dish : order.dishes()) {
                    restaurant.kitchen().prepare(dish, status ->
                            restaurant.cookStatus(id, "№" + order.id() + " — " + status));
                }
                restaurant.statistics().completed(order, id, start, System.nanoTime());
                restaurant.log("Повар " + id + " завершил заказ №" + order.id());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            restaurant.cookStatus(id, "Закончил работу");
        }
    }
}
