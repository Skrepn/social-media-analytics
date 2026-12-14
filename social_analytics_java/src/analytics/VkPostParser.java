package analytics;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;

public class VkPostParser extends AbstractPostParser {
    private static final ZoneOffset MSK = ZoneOffset.ofHours(3);

    public VkPostParser() {
        super("vk");
    }

    @Override
    public Post parse(Map<String, Object> raw) {
        // вк отдает дату как unix time, переводим в московское время
        long seconds = ((Number) raw.get("date")).longValue();
        LocalDateTime published = LocalDateTime.ofInstant(
                Instant.ofEpochSecond(seconds), MSK);
        Object reach = raw.get("reach");
        return new Post((String) raw.get("page"),
                ((Number) raw.get("id")).longValue(), published,
                count(raw, "likes"), count(raw, "comments"),
                count(raw, "reposts"), optionalCount(raw, "views"),
                reach == null ? null : number(reach));
    }
}
