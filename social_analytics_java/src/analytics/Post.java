package analytics;

import java.time.LocalDateTime;

// одна публикация уже в общем виде, неважно с какой площадки она пришла
public class Post {
    private final String page;
    private final long id;
    private final LocalDateTime published;
    private final int likes;
    private final int comments;
    private final int reposts;
    private final Integer views;   // null, если просмотры неизвестны
    private final Integer reach;   // null, если охват неизвестен

    public Post(String page, long id, LocalDateTime published, int likes,
                int comments, int reposts, Integer views, Integer reach) {
        this.page = page;
        this.id = id;
        this.published = published;
        this.likes = likes;
        this.comments = comments;
        this.reposts = reposts;
        this.views = views;
        this.reach = reach;
    }

    public String getPage() { return page; }
    public long getId() { return id; }
    public LocalDateTime getPublished() { return published; }
    public int getLikes() { return likes; }
    public int getComments() { return comments; }
    public Integer getViews() { return views; }
    public Integer getReach() { return reach; }

    public int reactions() {
        return likes + comments + reposts;
    }

    // ER одного поста в процентах от подписчиков
    public double er(int followers) {
        return reactions() * 100.0 / followers;
    }

    // ключ для поиска повторов: страница + номер записи
    public String key() {
        return page + "#" + id;
    }
}
