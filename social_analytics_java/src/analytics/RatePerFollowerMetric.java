package analytics;

import java.util.List;
import java.util.OptionalDouble;

// сумма по всем постам, деленная на подписчиков и число постов
public abstract class RatePerFollowerMetric implements Metric {

    protected abstract int value(Post post);

    @Override
    public OptionalDouble calculate(List<Post> posts, int followers) {
        long sum = 0;
        for (Post post : posts) {
            sum += value(post);
        }
        return OptionalDouble.of(sum * 100.0 / followers / posts.size());
    }
}
