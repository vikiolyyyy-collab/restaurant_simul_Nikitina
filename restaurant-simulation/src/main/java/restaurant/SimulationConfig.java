package restaurant;

public record SimulationConfig(int waiters, int cooks, int queueSize,
                               int stoves, int ovens, int grills,
                               int minIntervalMs, int maxIntervalMs,
                               int durationSeconds) {
    public SimulationConfig {
        if (waiters < 1 || cooks < 1 || queueSize < 1 || stoves < 1
                || ovens < 1 || grills < 1 || durationSeconds < 1
                || minIntervalMs < 1 || maxIntervalMs < minIntervalMs) {
            throw new IllegalArgumentException("Проверьте параметры симуляции");
        }
    }
}
