package analytics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class PageTest {

    @Test
    void followerChangeFromUnsortedSnapshots() {
        Page page = new Page("p");
        page.addSnapshot(new FollowerSnapshot("p", LocalDate.of(2026, 10, 9),
                5050));
        page.addSnapshot(new FollowerSnapshot("p", LocalDate.of(2026, 10, 1),
                5000));
        page.addSnapshot(new FollowerSnapshot("p", LocalDate.of(2026, 10, 5),
                5080));
        Page.FollowerChange change = page.followerChange();
        assertEquals(5000, change.first);
        assertEquals(5050, change.last);
        assertEquals(80, change.gain);
        assertEquals(-30, change.loss);
    }

    @Test
    void followerChangeWithoutSnapshots() {
        // по новой странице снимков может еще не быть
        assertNull(new Page("p").followerChange());
    }
}
