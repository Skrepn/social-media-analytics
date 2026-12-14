package analytics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PostParserTest {

    @Test
    void vkRecordIsNormalized() {
        PostParser parser = new VkPostParser();
        assertTrue(parser.supports(TestData.vkRaw()));
        Post post = parser.parse(TestData.vkRaw());
        assertEquals(LocalDateTime.of(2026, 10, 6, 12, 30),
                post.getPublished());
        assertEquals(50, post.reactions());
        assertEquals(500, post.getViews());
        assertEquals(1000, post.getReach());
    }

    @Test
    void telegramRecordIsNormalized() {
        Post post = new TelegramPostParser().parse(TestData.tgRaw());
        assertEquals(LocalDateTime.of(2026, 10, 6, 12, 30),
                post.getPublished());
        assertEquals(30, post.reactions());
        assertNull(post.getReach());
    }

    @Test
    void vkRecordWithoutViews() {
        // у старых постов вк не отдает поле views
        Map<String, Object> raw = TestData.vkRaw();
        raw.remove("views");
        assertNull(new VkPostParser().parse(raw).getViews());
    }
}
