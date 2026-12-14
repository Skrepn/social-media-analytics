package analytics;

import java.util.Map;

// общее для всех парсеров: проверка площадки и чтение чисел из записи
public abstract class AbstractPostParser implements PostParser {
    private final String platform;

    protected AbstractPostParser(String platform) {
        this.platform = platform;
    }

    @Override
    public boolean supports(Map<String, Object> raw) {
        return platform.equals(raw.get("platform"));
    }

    protected static int number(Object value) {
        return ((Number) value).intValue();
    }

    // у вк счетчики лежат внутри объекта: "likes": {"count": 12}
    @SuppressWarnings("unchecked")
    protected static int count(Map<String, Object> raw, String field) {
        Map<String, Object> inner = (Map<String, Object>) raw.get(field);
        return number(inner.get("count"));
    }

    // у старых постов вк не отдает просмотры, тогда возвращаем null
    @SuppressWarnings("unchecked")
    protected static Integer optionalCount(Map<String, Object> raw,
                                           String field) {
        Map<String, Object> inner = (Map<String, Object>) raw.get(field);
        return inner == null ? null : number(inner.get("count"));
    }
}
