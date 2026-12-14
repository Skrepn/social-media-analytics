package analytics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import org.junit.jupiter.api.Test;

class MetricTest {
    private static final double EPS = 1e-9;

    // считали вручную: ER (5 + 3) / 2, LR 60 / 1000 / 2, TR 15 / 1000 / 2
    private final List<Post> posts = List.of(
            TestData.post(1, 40, 5, 5, 500, 1000),
            TestData.post(2, 20, 10, 0, 300, null));

    private double value(Metric metric, List<Post> list) {
        return metric.calculate(list, 1000).getAsDouble();
    }

    @Test
    void handCalculatedValues() {
        assertEquals(4.0, value(new EngagementRate(), posts), EPS);
        assertEquals(10.0, value(new ViewEngagementRate(), posts), EPS);
        assertEquals(5.0, value(new ReachEngagementRate(), posts), EPS);
        assertEquals(3.0, value(new LikeRate(), posts), EPS);
        assertEquals(0.75, value(new TalkRate(), posts), EPS);
    }

    @Test
    void errIsEmptyWithoutReach() {
        List<Post> noReach = List.of(TestData.post(1, 40, 5, 5, 500, null));
        assertFalse(new ReachEngagementRate().calculate(noReach, 1000)
                .isPresent());
    }

    @Test
    void erViewSkipsPostWithZeroViews() {
        List<Post> list = List.of(TestData.post(1, 40, 5, 5, 500, null),
                TestData.post(2, 40, 5, 5, 0, null));
        assertEquals(10.0, value(new ViewEngagementRate(), list), EPS);
    }
}
