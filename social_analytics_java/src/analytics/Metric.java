package analytics;

import java.util.List;
import java.util.OptionalDouble;

// показатель страницы, пустое значение значит что посчитать нельзя
public interface Metric {
    String name();

    OptionalDouble calculate(List<Post> posts, int followers);
}
