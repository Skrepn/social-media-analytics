package analytics;

import java.util.List;
import java.util.OptionalDouble;

// показатель считается для каждого поста, потом берется среднее
public abstract class AveragePerPostMetric implements Metric {

    // пустое значение, если для этого поста показатель не считается
    protected abstract OptionalDouble perPost(Post post, int followers);

    @Override
    public OptionalDouble calculate(List<Post> posts, int followers) {
        double sum = 0;
        int counted = 0;
        for (Post post : posts) {
            OptionalDouble value = perPost(post, followers);
            if (value.isPresent()) {
                sum += value.getAsDouble();
                counted++;
            }
        }
        return counted == 0 ? OptionalDouble.empty()
                            : OptionalDouble.of(sum / counted);
    }
}
