package analytics;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.stream.Collectors;

public class ConsoleReport implements ReportWriter {
    private static final String[] WEEKDAYS =
            {"пн", "вт", "ср", "чт", "пт", "сб", "вс"};
    private final PrintStream out;

    public ConsoleReport(PrintStream out) {
        this.out = out;
    }

    // точка вместо запятой, чтобы вывод совпадал с версией на python
    private static String f(String pattern, Object... args) {
        return String.format(Locale.ROOT, pattern, args);
    }

    private static String percent(OptionalDouble value, String pattern) {
        return value.isPresent() ? f(pattern, value.getAsDouble()) + " %"
                                 : "нет данных";
    }

    @Override
    public void writeSummary(int loaded, int removed) {
        out.println(f("Загружено публикаций: %d, удалено повторов: %d",
                loaded, removed));
    }

    @Override
    public void writePage(Page page, Page.FollowerChange change,
                          Map<String, OptionalDouble> m, List<Post> top,
                          PageAnalyzer.BestTime best) {
        out.println();
        out.println(f("Страница %s: подписчики %d -> %d (прирост +%d, спад %d)",
                page.getName(), change.first, change.last, change.gain,
                change.loss));
        out.println(f("  Публикаций: %d, ER = %s, ER view = %s, ERR = %s",
                page.getPosts().size(), percent(m.get("ER"), "%.2f"),
                percent(m.get("ER view"), "%.2f"),
                percent(m.get("ERR"), "%.2f")));
        out.println(f("  LR = %s, TR = %s", percent(m.get("LR"), "%.2f"),
                percent(m.get("TR"), "%.3f")));
        out.println("  Лучшие публикации: " + top.stream()
                .map(p -> f("№%d (%.2f %%)", p.getId(), p.er(change.last)))
                .collect(Collectors.joining(", ")));
        if (best != null) {
            out.println(f("  Лучшее время: %s %d:00, средний ER %.2f %% "
                    + "(%d публ.)", WEEKDAYS[best.day], best.hour, best.avgEr,
                    best.posts));
        }
    }

    @Override
    public void writeSkipped(Page page, String reason) {
        out.println();
        out.println(f("Страница %s: %s, показатели не считаются",
                page.getName(), reason));
    }
}
