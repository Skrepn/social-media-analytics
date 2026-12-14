package analytics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// страница со своими постами и снимками подписчиков
public class Page {
    private final String name;
    private final List<Post> posts = new ArrayList<>();
    private final List<FollowerSnapshot> snapshots = new ArrayList<>();

    public Page(String name) {
        this.name = name;
    }

    public String getName() { return name; }
    public List<Post> getPosts() { return posts; }

    public void addPost(Post post) { posts.add(post); }

    public void addSnapshot(FollowerSnapshot snapshot) {
        snapshots.add(snapshot);
    }

    // смотрим разницу между соседними снимками,
    // плюс идет в прирост, минус в спад
    public FollowerChange followerChange() {
        // по новой странице снимков может еще не быть
        if (snapshots.isEmpty()) {
            return null;
        }
        List<FollowerSnapshot> sorted = new ArrayList<>(snapshots);
        sorted.sort(Comparator.comparing(FollowerSnapshot::getDate));
        int gain = 0;
        int loss = 0;
        for (int i = 1; i < sorted.size(); i++) {
            int delta = sorted.get(i).getCount() - sorted.get(i - 1).getCount();
            if (delta > 0) {
                gain += delta;
            } else {
                loss += delta;
            }
        }
        return new FollowerChange(sorted.get(0).getCount(),
                sorted.get(sorted.size() - 1).getCount(), gain, loss);
    }

    public static class FollowerChange {
        public final int first;
        public final int last;   // это и есть число подписчиков для ER
        public final int gain;
        public final int loss;

        FollowerChange(int first, int last, int gain, int loss) {
            this.first = first;
            this.last = last;
            this.gain = gain;
            this.loss = loss;
        }
    }
}
