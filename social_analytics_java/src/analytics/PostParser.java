package analytics;

import java.util.Map;

// разбирает сырую запись одной площадки, на каждую площадку свой класс
public interface PostParser {
    boolean supports(Map<String, Object> raw);

    Post parse(Map<String, Object> raw);
}
