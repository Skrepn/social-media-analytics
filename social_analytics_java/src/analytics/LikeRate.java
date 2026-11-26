package analytics;

// LR: доля лайков
public class LikeRate extends RatePerFollowerMetric {
    @Override
    public String name() { return "LR"; }

    @Override
    protected int value(Post post) { return post.getLikes(); }
}
