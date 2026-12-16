package restaurant;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public record Order(int id, List<Dish> dishes, long createdAt) {
    static final Order STOP = new Order(-1, List.of(), 0);

    public Order {
        dishes = List.copyOf(dishes);
    }

    static Order random(int id) {
        var random = ThreadLocalRandom.current();
        var dishes = new ArrayList<Dish>();
        int count = random.nextInt(1, 4);
        Dish[] menu = Dish.values();
        for (int i = 0; i < count; i++) {
            dishes.add(menu[random.nextInt(menu.length)]);
        }
        return new Order(id, dishes, System.nanoTime());
    }

    String description() {
        return dishes.stream().map(d -> d.title).collect(Collectors.joining(", "));
    }
}
