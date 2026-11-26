package analytics;

import java.time.LocalDateTime;
import java.util.Map;

public class TelegramPostParser extends AbstractPostParser {

    public TelegramPostParser() {
        super("telegram");
    }

    @Override
    public Post parse(Map<String, Object> raw) {
        // в телеграме охвата нет, у чужого канала его не узнать
        return new Post((String) raw.get("page"),
                ((Number) raw.get("id")).longValue(),
                LocalDateTime.parse((String) raw.get("date")),
                number(raw.get("reactions")), number(raw.get("replies")),
                number(raw.get("forwards")), number(raw.get("views")),
                null);
    }
}
