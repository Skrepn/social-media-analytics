package analytics;

import java.util.OptionalDouble;

// ER view: реакции к числу просмотров
public class ViewEngagementRate extends AveragePerPostMetric {
    @Override
    public String name() { return "ER view"; }

    @Override
    protected OptionalDouble perPost(Post post, int followers) {
        Integer views = post.getViews();
        // без просмотров пост пропускаем, иначе деление на ноль
        if (views == null || views == 0) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(post.reactions() * 100.0 / views);
    }
}
