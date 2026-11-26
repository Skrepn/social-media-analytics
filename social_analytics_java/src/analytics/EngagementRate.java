package analytics;

import java.util.OptionalDouble;

// ER: реакции к числу подписчиков
public class EngagementRate extends AveragePerPostMetric {
    @Override
    public String name() { return "ER"; }

    @Override
    protected OptionalDouble perPost(Post post, int followers) {
        return OptionalDouble.of(post.er(followers));
    }
}
