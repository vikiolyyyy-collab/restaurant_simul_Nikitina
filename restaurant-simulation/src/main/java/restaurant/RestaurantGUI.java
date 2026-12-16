package restaurant;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.util.Locale;

final class RestaurantGUI extends JFrame {
    private final JSpinner waiters = spinner(3, 1, 30, 1);
    private final JSpinner cooks = spinner(3, 1, 30, 1);
    private final JSpinner queueSize = spinner(5, 1, 100, 1);
    private final JSpinner stoves = spinner(2, 1, 20, 1);
    private final JSpinner ovens = spinner(1, 1, 20, 1);
    private final JSpinner grills = spinner(1, 1, 20, 1);
    private final JSpinner minInterval = spinner(700, 50, 60000, 50);
    private final JSpinner maxInterval = spinner(1600, 50, 60000, 50);
    private final JSpinner duration = spinner(20, 1, 600, 1);
    private final JSpinner[] fields = {waiters, cooks, queueSize, stoves, ovens, grills, minInterval, maxInterval, duration};
    private final JButton start = new JButton("Открыть ресторан");
    private final JButton close = new JButton("Закрыть приём заказов");
    private final JButton save = new JButton("Сохранить CSV");
    private final JLabel state = new JLabel("Ресторан не запущен");
    private final JLabel counters = new JLabel("Принято: 0     Выполнено: 0     В работе: 0");
    private final JLabel waiting = new JLabel("Среднее ожидание: —");
    private final JProgressBar queueBar = new JProgressBar();
    private final DefaultTableModel staff = model("Сотрудник", "Состояние", "Готово");
    private final DefaultTableModel equipment = model("Оборудование", "Занято", "Всего", "Пик");
    private final DefaultTableModel orders = model("№", "Состав заказа");
    private final JTextArea log = new JTextArea();
    private final JTextArea report = new JTextArea();
    private final JTabbedPane tabs = new JTabbedPane();
    private Restaurant restaurant;
    private final Timer timer;

    RestaurantGUI() {
        super("Симулятор ресторана — Producer / Consumer");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1100, 760);
        setMinimumSize(new Dimension(900, 620));
        setLocationRelativeTo(null);
        var root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setContentPane(root);
        root.add(settings(), BorderLayout.NORTH);
        root.add(tabs, BorderLayout.CENTER);
        tabs.addTab("Состояние ресторана", dashboard());
        tabs.addTab("Журнал событий", scrollText(log));
        tabs.addTab("Итоговый отчёт", scrollText(report));
        report.setText("Отчёт будет сформирован после завершения всех принятых заказов.");
        var buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(start); buttons.add(close); buttons.add(save);
        root.add(buttons, BorderLayout.SOUTH);
        close.setEnabled(false); save.setEnabled(false);
        start.addActionListener(e -> startSimulation());
        close.addActionListener(e -> { restaurant.close(); close.setEnabled(false); });
        save.addActionListener(e -> saveReport());
        timer = new Timer(250, e -> refresh());
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                if (restaurant != null && restaurant.state() != Restaurant.State.CLOSED) {
                    restaurant.close();
                    close.setEnabled(false);
                    JOptionPane.showMessageDialog(RestaurantGUI.this,
                            "Приём заказов остановлен. Дождитесь выполнения принятых заказов.");
                } else dispose();
            }
        });
    }

    private JPanel settings() {
        var panel = new JPanel(new GridLayout(3, 3, 10, 5));
        panel.setBorder(BorderFactory.createTitledBorder("Настройки симуляции"));
        String[] labels = {"Официанты", "Повара", "Размер очереди", "Плиты", "Духовки", "Грили",
                "Мин. интервал, мс", "Макс. интервал, мс", "Время работы, с"};
        for (int i = 0; i < fields.length; i++) {
            var item = new JPanel(new BorderLayout(8, 0));
            item.add(new JLabel(labels[i]), BorderLayout.WEST);
            item.add(fields[i], BorderLayout.CENTER);
            panel.add(item);
        }
        return panel;
    }

    private JPanel dashboard() {
        var panel = new JPanel(new BorderLayout(8, 8));
        var summary = new JPanel(new GridLayout(4, 1, 0, 5));
        summary.setBorder(BorderFactory.createEmptyBorder(7, 5, 7, 5));
        state.setFont(state.getFont().deriveFont(Font.BOLD, 17f));
        summary.add(state); summary.add(counters); summary.add(waiting);
        queueBar.setStringPainted(true); queueBar.setString("Очередь: 0"); summary.add(queueBar);
        panel.add(summary, BorderLayout.NORTH);
        var right = new JPanel(new GridLayout(2, 1, 0, 8));
        right.add(tablePanel("Кухонное оборудование", equipment));
        right.add(tablePanel("Заказы в очереди", orders));
        var split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tablePanel("Сотрудники", staff), right);
        split.setResizeWeight(0.5);
        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private static JScrollPane tablePanel(String name, DefaultTableModel model) {
        var table = new JTable(model);
        table.setRowHeight(26);
        table.getTableHeader().setReorderingAllowed(false);
        if (model.getColumnCount() == 3) table.getColumnModel().getColumn(1).setPreferredWidth(230);
        if (model.getColumnCount() == 2) table.getColumnModel().getColumn(1).setPreferredWidth(260);
        var pane = new JScrollPane(table);
        pane.setBorder(BorderFactory.createTitledBorder(name));
        return pane;
    }

    private static JScrollPane scrollText(JTextArea area) {
        area.setEditable(false);
        area.setMargin(new Insets(10, 10, 10, 10));
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        return new JScrollPane(area);
    }

    private static JSpinner spinner(int value, int min, int max, int step) {
        return new JSpinner(new SpinnerNumberModel(value, min, max, step));
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private static int value(JSpinner spinner) { return (int) spinner.getValue(); }

    private void startSimulation() {
        try {
            for (JSpinner field : fields) field.commitEdit();
            var config = new SimulationConfig(value(waiters), value(cooks), value(queueSize),
                    value(stoves), value(ovens), value(grills), value(minInterval), value(maxInterval), value(duration));
            restaurant = new Restaurant(config);
            queueBar.setMaximum(config.queueSize());
            for (JSpinner field : fields) field.setEnabled(false);
            start.setEnabled(false); close.setEnabled(true); save.setEnabled(false);
            report.setText("Отчёт формируется после закрытия ресторана.");
            tabs.setSelectedIndex(0);
            restaurant.start();
            timer.start();
            refresh();
        } catch (IllegalArgumentException | java.text.ParseException e) {
            JOptionPane.showMessageDialog(this, "Проверьте параметры: минимальный интервал не должен превышать максимальный.", "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void refresh() {
        var stats = restaurant.statistics().snapshot();
        var current = restaurant.state();
        state.setText(switch (current) {
            case READY -> "Ресторан не запущен";
            case OPEN -> "Ресторан открыт";
            case CLOSING -> "Закрытие — готовятся оставшиеся заказы";
            case CLOSED -> "Ресторан закрыт";
        } + String.format(Locale.ROOT, "    |    %.1f с", restaurant.elapsedNanos()/1e9));
        counters.setText("Принято: " + stats.accepted() + "     Выполнено: " + stats.completed()
                + "     Не завершено: " + (stats.accepted() - stats.completed()));
        waiting.setText(String.format(Locale.ROOT, "Среднее ожидание: %.2f с     |     Макс. ожидание: %.2f с", stats.averageWaitMs()/1000, stats.maxWaitMs()/1000));
        var pending = restaurant.pending();
        queueBar.setValue(pending.size());
        queueBar.setString("Очередь: " + pending.size() + " / " + queueBar.getMaximum());
        staff.setRowCount(0);
        var w = restaurant.waiterStates();
        var c = restaurant.cookStates();
        for (int i = 0; i < w.size(); i++) staff.addRow(new Object[]{"Официант " + (i + 1), w.get(i), "—"});
        for (int i = 0; i < c.size(); i++) staff.addRow(new Object[]{"Повар " + (i + 1), c.get(i), stats.cooks().get(i).completed()});
        equipment.setRowCount(0);
        for (var r : restaurant.kitchen().snapshot()) equipment.addRow(new Object[]{r.name(), r.inUse(), r.capacity(), r.peak()});
        orders.setRowCount(0);
        for (Order o : pending) orders.addRow(new Object[]{o.id(), o.description()});
        String events = String.join("\n", restaurant.events());
        if (!log.getText().equals(events)) {
            boolean atBottom = log.getCaretPosition() == log.getDocument().getLength();
            log.setText(events);
            if (atBottom) log.setCaretPosition(log.getDocument().getLength());
        }
        if (current != Restaurant.State.OPEN) close.setEnabled(false);
        if (current == Restaurant.State.CLOSED) {
            timer.stop();
            report.setText(Report.text(restaurant));
            report.setCaretPosition(0);
            for (JSpinner field : fields) field.setEnabled(true);
            start.setEnabled(true); save.setEnabled(true);
            tabs.setSelectedIndex(2);
        }
    }

    private void saveReport() {
        var chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("restaurant-orders.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path path = chooser.getSelectedFile().toPath();
        if (!path.toString().toLowerCase(Locale.ROOT).endsWith(".csv")) path = Path.of(path + ".csv");
        try {
            if (java.nio.file.Files.exists(path) && JOptionPane.showConfirmDialog(this,
                    "Файл существует. Перезаписать?", "Сохранение", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            Report.exportCsv(restaurant, path);
            JOptionPane.showMessageDialog(this, "Отчёт по заказам сохранён.");
        } catch (java.io.IOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Ошибка записи", JOptionPane.ERROR_MESSAGE);
        }
    }
}
