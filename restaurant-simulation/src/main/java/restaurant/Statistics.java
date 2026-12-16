package restaurant;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;

public final class Statistics {
    private final Map<Integer, Result> results = new HashMap<>();
    private final Set<Integer> accepted = new HashSet<>();
    private final long[] cookBusy;
    private final int[] cookOrders;

    Statistics(int cooks) {
        cookBusy = new long[cooks];
        cookOrders = new int[cooks];
    }

    public record Result(int id, String dishes, int cook, long waitNanos, long serviceNanos) {}
    public record CookState(int id, int completed, long busyNanos) {}
    public record Snapshot(int accepted, int completed, double averageWaitMs, double maxWaitMs,
                           double averageServiceMs, List<CookState> cooks, List<Result> orders) {}

    synchronized void accepted(Order order) {
        accepted.add(order.id());
    }

    synchronized void completed(Order order, int cook, long start, long end) {
        accepted.add(order.id());
        long busy = end - start;
        results.put(order.id(), new Result(order.id(), order.description(), cook,
                start - order.createdAt(), busy));
        cookBusy[cook - 1] += busy;
        cookOrders[cook - 1]++;
    }

    public synchronized Snapshot snapshot() {
        var cooks = new ArrayList<CookState>();
        for (int i = 0; i < cookBusy.length; i++) {
            cooks.add(new CookState(i + 1, cookOrders[i], cookBusy[i]));
        }
        var orders = results.values().stream().sorted(Comparator.comparingInt(Result::id)).toList();
        double avgWait = orders.stream().mapToLong(Result::waitNanos).average().orElse(0) / 1e6;
        double maxWait = orders.stream().mapToLong(Result::waitNanos).max().orElse(0) / 1e6;
        double avgService = orders.stream().mapToLong(Result::serviceNanos).average().orElse(0) / 1e6;
        return new Snapshot(accepted.size(), orders.size(), avgWait, maxWait, avgService, List.copyOf(cooks), orders);
    }
}
