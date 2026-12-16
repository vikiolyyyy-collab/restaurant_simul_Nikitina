package restaurant;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

final class Report {
    static double percent(long busy, long elapsed, int capacity) {
        return elapsed == 0 ? 0 : 100.0 * busy / elapsed / capacity;
    }

    static String text(Restaurant restaurant) {
        var stats = restaurant.statistics().snapshot();
        var config = restaurant.config();
        long elapsed = restaurant.elapsedNanos();
        StringBuilder report = new StringBuilder();
        report.append("ИТОГОВЫЙ ОТЧЁТ\n\n");
        report.append(String.format(Locale.ROOT, "Официанты: %d; повара: %d; очередь: %d%n", config.waiters(), config.cooks(), config.queueSize()));
        report.append(String.format(Locale.ROOT, "Плиты: %d; духовки: %d; грили: %d%n", config.stoves(), config.ovens(), config.grills()));
        report.append(String.format(Locale.ROOT, "Интервалы: %d–%d мс; плановое время приёма: %d с%n", config.minIntervalMs(), config.maxIntervalMs(), config.durationSeconds()));
        report.append(String.format(Locale.ROOT, "Общее время с завершением заказов: %.2f с%n", elapsed / 1e9));
        report.append(String.format(Locale.ROOT, "Принято: %d%nВыполнено: %d%nНе выполнено: %d%n", stats.accepted(), stats.completed(), stats.accepted() - stats.completed()));
        report.append(String.format(Locale.ROOT, "Среднее ожидание: %.2f с%nМаксимальное ожидание: %.2f с%nСреднее обслуживание: %.2f с%n", stats.averageWaitMs()/1000, stats.maxWaitMs()/1000, stats.averageServiceMs()/1000));
        report.append("\nЗагрузка поваров (включая ожидание оборудования):\n");
        for (var cook : stats.cooks()) {
            report.append(String.format(Locale.ROOT, "Повар %d: %d заказов, %.1f%%%n", cook.id(), cook.completed(), percent(cook.busyNanos(), elapsed, 1)));
        }
        report.append("\nЗагрузка оборудования:\n");
        for (var equipment : restaurant.kitchen().snapshot()) {
            report.append(String.format(Locale.ROOT, "%s: %.1f%%, максимум одновременно %d из %d%n", equipment.name(), percent(equipment.busyNanos(), elapsed, equipment.capacity()), equipment.peak(), equipment.capacity()));
        }
        report.append("\nВсе принятые заказы выполнены: ").append(stats.accepted() == stats.completed() ? "да" : "нет");
        return report.toString();
    }

    static void exportCsv(Restaurant restaurant, Path path) throws IOException {
        StringBuilder csv = new StringBuilder("\uFEFFНомер;Блюда;Повар;Ожидание (мс);Обслуживание (мс)\n");
        for (var order : restaurant.statistics().snapshot().orders()) {
            csv.append(order.id()).append(';').append('"').append(order.dishes()).append('"').append(';')
                    .append(order.cook()).append(';').append(order.waitNanos()/1_000_000).append(';')
                    .append(order.serviceNanos()/1_000_000).append('\n');
        }
        Files.writeString(path, csv, StandardCharsets.UTF_8);
    }
}
