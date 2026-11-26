package analytics;

import java.time.LocalDate;

// число подписчиков страницы на какую-то дату
public class FollowerSnapshot {
    private final String page;
    private final LocalDate date;
    private final int count;

    public FollowerSnapshot(String page, LocalDate date, int count) {
        this.page = page;
        this.date = date;
        this.count = count;
    }

    public String getPage() { return page; }
    public LocalDate getDate() { return date; }
    public int getCount() { return count; }
}
