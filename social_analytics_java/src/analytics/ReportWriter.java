package analytics;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

// куда выводить отчет: сейчас в консоль, потом можно в файл или pdf
public interface ReportWriter {
    void writeSummary(int loaded, int removed);

    void writePage(Page page, Page.FollowerChange change,
                   Map<String, OptionalDouble> metrics, List<Post> top,
                   PageAnalyzer.BestTime best);

    // страница, по которой показатели посчитать нельзя
    void writeSkipped(Page page, String reason);
}
