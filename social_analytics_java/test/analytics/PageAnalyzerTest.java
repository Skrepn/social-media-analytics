package analytics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class PageAnalyzerTest {
    private final PageAnalyzer analyzer = new PageAnalyzer();

    @Test
    void deduplicateKeepsFirstCopy() {
        LocalDateTime t = TestData.MONDAY;
        List<Post> unique = analyzer.deduplicate(List.of(
                TestData.post(1, "a", t, 1), TestData.post(2, "a", t, 5),
                TestData.post(1, "a", t, 99), TestData.post(1, "b", t, 7)));
        assertEquals(3, unique.size());
        assertEquals(1, unique.get(0).getLikes());
    }

    @Test
    void topPostsInDescendingOrder() {
        LocalDateTime t = TestData.MONDAY;
        List<Post> posts = List.of(TestData.post(1, "a", t, 10),
                TestData.post(2, "a", t, 90), TestData.post(3, "a", t, 50));
        List<Post> top = analyzer.topPosts(posts, 1000, 2);
        assertEquals(2, top.get(0).getId());
        assertEquals(3, top.get(1).getId());
        assertEquals(3, analyzer.topPosts(posts, 1000, 5).size());
    }

    @Test
    void bestTimeWithHighestAverage() {
        // пн 10:00 ER 2 и 4, вт 18:00 ER 5 и 5, ср 12:00 один пост с ER 9
        LocalDateTime mon = TestData.MONDAY;
        LocalDateTime tue = LocalDateTime.of(2026, 10, 6, 18, 0);
        LocalDateTime wed = LocalDateTime.of(2026, 10, 7, 12, 0);
        List<Post> posts = List.of(TestData.post(1, "a", mon, 20),
                TestData.post(2, "a", mon, 40), TestData.post(3, "a", tue, 50),
                TestData.post(4, "a", tue, 50), TestData.post(5, "a", wed, 90));
        PageAnalyzer.BestTime best = analyzer.bestTime(posts, 1000);
        assertEquals(1, best.day);
        assertEquals(18, best.hour);
        assertEquals(2, best.posts);
        assertEquals(5.0, best.avgEr, 1e-9);
    }

    @Test
    void bestTimeIsNullWhenOnePostPerSlot() {
        List<Post> posts = List.of(
                TestData.post(1, "a", TestData.MONDAY, 10),
                TestData.post(2, "a", TestData.MONDAY.plusHours(1), 10));
        assertNull(analyzer.bestTime(posts, 1000));
    }
}
