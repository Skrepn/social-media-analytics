package analytics;

import java.util.OptionalDouble;

// ERR: реакции к охвату, только для постов где охват известен
public class ReachEngagementRate extends AveragePerPostMetric {
    @Override
    public String name() { return "ERR"; }

    @Override
    protected OptionalDouble perPost(Post post, int followers) {
        Integer reach = post.getReach();
        if (reach == null || reach == 0) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(post.reactions() * 100.0 / reach);
    }
}
