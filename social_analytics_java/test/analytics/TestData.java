package analytics;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

// заготовки записей и постов для тестов
final class TestData {
    static final LocalDateTime MONDAY = LocalDateTime.of(2026, 10, 5, 10, 0);

    private TestData() {
    }

    // запись вк в том виде, как ее отдает gson: числа приходят как Double
    static Map<String, Object> vkRaw() {
        Map<String, Object> raw = new HashMap<>();
        raw.put("platform", "vk");
        raw.put("page", "cafe_vk");
        raw.put("id", 1.0);
        raw.put("date", 1791279000.0);
        raw.put("likes", Map.of("count", 40.0));
        raw.put("comments", Map.of("count", 5.0));
        raw.put("reposts", Map.of("count", 5.0));
        raw.put("views", Map.of("count", 500.0));
        raw.put("reach", 1000.0);
        return raw;
    }

    static Map<String, Object> tgRaw() {
        Map<String, Object> raw = new HashMap<>();
        raw.put("platform", "telegram");
        raw.put("page", "rival_tg");
        raw.put("id", 1.0);
        raw.put("date", "2026-10-06T12:30");
        raw.put("reactions", 20.0);
        raw.put("replies", 10.0);
        raw.put("forwards", 0.0);
        raw.put("views", 300.0);
        return raw;
    }

    static Post post(long id, int likes, int comments, int reposts,
                     int views, Integer reach) {
        return new Post("p", id, MONDAY, likes, comments, reposts, views,
                reach);
    }

    static Post post(long id, String page, LocalDateTime published,
                     int likes) {
        return new Post(page, id, published, likes, 0, 0, 500, null);
    }
}
