package restaurant;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;

public final class Restaurant {
    public enum State { READY, OPEN, CLOSING, CLOSED }

    private final SimulationConfig config;
    private final ArrayBlockingQueue<Order> queue;
    private final Kitchen kitchen;
    private final Statistics statistics;
    private final AtomicBoolean accepting = new AtomicBoolean();
    private final CountDownLatch closeRequest = new CountDownLatch(1);
    private final CountDownLatch finished = new CountDownLatch(1);
    private final AtomicInteger orderIds = new AtomicInteger();
    private final AtomicReferenceArray<String> waiterStates, cookStates;
    private final List<Thread> waiters = new ArrayList<>(), cooks = new ArrayList<>();
    private final ArrayDeque<String> events = new ArrayDeque<>();
    private volatile State state = State.READY;
    private volatile long startedAt, endedAt;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");

    public Restaurant(SimulationConfig config) {
        this.config = config;
        queue = new ArrayBlockingQueue<>(config.queueSize(), true);
        kitchen = new Kitchen(config);
        statistics = new Statistics(config.cooks());
        waiterStates = new AtomicReferenceArray<>(config.waiters());
        cookStates = new AtomicReferenceArray<>(config.cooks());
        for (int i = 0; i < config.waiters(); i++) {
            int id = i + 1;
            waiterStates.set(i, "Ожидает запуска");
            waiters.add(new Thread(new Waiter(id, this), "waiter-" + id));
        }
        for (int i = 0; i < config.cooks(); i++) {
            int id = i + 1;
            cookStates.set(i, "Ожидает запуска");
            cooks.add(new Thread(new Cook(id, this), "cook-" + id));
        }
    }

    public synchronized void start() {
        if (state != State.READY) throw new IllegalStateException("Ресторан уже запускался");
        startedAt = System.nanoTime();
        accepting.set(true);
        state = State.OPEN;
        log("Ресторан открыт");
        cooks.forEach(Thread::start);
        waiters.forEach(Thread::start);
        new Thread(this::manageClosing, "restaurant-manager").start();
    }

    public void close() {
        if (state == State.OPEN) closeRequest.countDown();
    }

    private void manageClosing() {
        try {
            closeRequest.await(config.durationSeconds(), TimeUnit.SECONDS);
            accepting.set(false);
            state = State.CLOSING;
            log("Приём заказов прекращён. Завершаем принятые заказы.");
            waiters.forEach(Thread::interrupt);
            for (Thread waiter : waiters) waiter.join();
            // Сигналы завершения добавляются строго после всех обычных заказов.
            for (int i = 0; i < cooks.size(); i++) queue.put(Order.STOP);
            for (Thread cook : cooks) cook.join();
            endedAt = System.nanoTime();
            log("Ресторан закрыт. Все принятые заказы выполнены.");
            state = State.CLOSED;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log("Прерван управляющий поток");
        } finally {
            finished.countDown();
        }
    }

    boolean isAccepting() { return accepting.get(); }
    int nextOrderId() { return orderIds.incrementAndGet(); }
    SimulationConfig config() { return config; }
    Kitchen kitchen() { return kitchen; }
    Statistics statistics() { return statistics; }

    void submit(Order order) throws InterruptedException {
        queue.put(order);
        statistics.accepted(order);
    }

    Order take() throws InterruptedException { return queue.take(); }
    void waiterStatus(int id, String status) { waiterStates.set(id - 1, status); }
    void cookStatus(int id, String status) { cookStates.set(id - 1, status); }

    synchronized void log(String message) {
        events.addLast(LocalTime.now().format(CLOCK) + "  " + message);
        if (events.size() > 250) events.removeFirst();
    }

    public synchronized List<String> events() { return List.copyOf(events); }
    public State state() { return state; }
    public long elapsedNanos() {
        if (startedAt == 0) return 0;
        return (endedAt == 0 ? System.nanoTime() : endedAt) - startedAt;
    }
    public int queuedOrders() { return (int) queue.stream().filter(o -> o != Order.STOP).count(); }
    public List<Order> pending() { return queue.stream().filter(o -> o != Order.STOP).toList(); }
    public List<String> waiterStates() { return states(waiterStates); }
    public List<String> cookStates() { return states(cookStates); }
    private static List<String> states(AtomicReferenceArray<String> source) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < source.length(); i++) result.add(source.get(i));
        return result;
    }
    public boolean awaitClosed(long timeout, TimeUnit unit) throws InterruptedException {
        return finished.await(timeout, unit) && state == State.CLOSED;
    }
}
