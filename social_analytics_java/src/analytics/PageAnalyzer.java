package analytics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;

// алгоритмы, которые работают со списком постов
public class PageAnalyzer {
    private static final int MIN_POSTS_IN_SLOT = 2;  // одному посту не верим

    // api иногда отдает один и тот же пост дважды, оставляем первый
    public List<Post> deduplicate(List<Post> posts) {
        Set<String> seen = new HashSet<>();
        List<Post> unique = new ArrayList<>();
        for (Post post : posts) {
            if (seen.add(post.key())) {
                unique.add(post);
            }
        }
        return unique;
    }

    // куча держит только k лучших, весь список не сортируем
    public List<Post> topPosts(List<Post> posts, int followers, int k) {
        Comparator<Post> byEr =
                Comparator.comparingDouble(p -> p.er(followers));
        PriorityQueue<Post> heap = new PriorityQueue<>(byEr);
        for (Post post : posts) {
            if (heap.size() < k) {
                heap.add(post);
            } else if (post.er(followers) > heap.peek().er(followers)) {
                heap.poll();
                heap.add(post);
            }
        }
        List<Post> top = new ArrayList<>(heap);
        top.sort(byEr.reversed());
        return top;
    }

    // таблица 7 на 24: день недели и час, в ячейке сумма ER и число постов
    public BestTime bestTime(List<Post> posts, int followers) {
        double[][] sums = new double[7][24];
        int[][] counts = new int[7][24];
        for (Post post : posts) {
            int day = post.getPublished().getDayOfWeek().getValue() - 1;
            int hour = post.getPublished().getHour();
            sums[day][hour] += post.er(followers);
            counts[day][hour]++;
        }
        BestTime best = null;
        for (int day = 0; day < 7; day++) {
            for (int hour = 0; hour < 24; hour++) {
                if (counts[day][hour] >= MIN_POSTS_IN_SLOT) {
                    double avg = sums[day][hour] / counts[day][hour];
                    if (best == null || avg > best.avgEr) {
                        best = new BestTime(day, hour, avg, counts[day][hour]);
                    }
                }
            }
        }
        return best;
    }

    public static class BestTime {
        public final int day;
        public final int hour;
        public final double avgEr;
        public final int posts;

        BestTime(int day, int hour, double avgEr, int posts) {
            this.day = day;
            this.hour = hour;
            this.avgEr = avgEr;
            this.posts = posts;
        }
    }
}
