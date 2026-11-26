package analytics;

// TR: доля комментариев
public class TalkRate extends RatePerFollowerMetric {
    @Override
    public String name() { return "TR"; }

    @Override
    protected int value(Post post) { return post.getComments(); }
}
