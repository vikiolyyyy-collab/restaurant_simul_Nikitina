package restaurant;

public enum Dish {
    SOUP("Суп", Equipment.STOVE, 1200),
    PASTA("Паста", Equipment.STOVE, 1700),
    PIZZA("Пицца", Equipment.OVEN, 2500),
    PIE("Пирог", Equipment.OVEN, 2100),
    STEAK("Стейк", Equipment.GRILL, 2000),
    VEGETABLES("Овощи", Equipment.GRILL, 1000);

    final String title;
    final Equipment equipment;
    final int timeMs;

    Dish(String title, Equipment equipment, int timeMs) {
        this.title = title;
        this.equipment = equipment;
        this.timeMs = timeMs;
    }

    public enum Equipment {
        STOVE("Плита"), OVEN("Духовка"), GRILL("Гриль");

        final String title;
        Equipment(String title) { this.title = title; }
    }
}
