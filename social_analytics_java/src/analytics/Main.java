package analytics;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

public class Main {
    private static final int TOP_K = 3;  // сколько лучших постов выводить
    // в файлах лежит список json-объектов, каждый gson отдает как Map
    private static final Type RECORDS =
            new TypeToken<List<Map<String, Object>>>() {}.getType();

    public static void main(String[] args) throws IOException {
        String dir = args.length > 0 ? args[0] : "../social_analytics/data";
        run(Paths.get(dir), new PrintStream(
                new FileOutputStream(FileDescriptor.out), true, "UTF-8"));
    }

    // вся работа программы, вынесена отдельно, чтобы ее можно было тестировать
    static void run(Path dataDir, PrintStream out) throws IOException {
        // чтобы добавить площадку, достаточно дописать сюда новый парсер
        List<PostParser> parsers =
                List.of(new VkPostParser(), new TelegramPostParser());
        // и новый показатель тоже просто добавляется в этот список
        List<Metric> metrics = List.of(new EngagementRate(),
                new ViewEngagementRate(), new ReachEngagementRate(),
                new LikeRate(), new TalkRate());

        Gson gson = new Gson();
        List<Map<String, Object>> rawPosts =
                gson.fromJson(read(dataDir.resolve("posts.json")), RECORDS);
        List<Map<String, Object>> rawSnaps =
                gson.fromJson(read(dataDir.resolve("followers.json")), RECORDS);

        List<Post> posts = new ArrayList<>();
        for (Map<String, Object> raw : rawPosts) {
            PostParser parser = parsers.stream().filter(p -> p.supports(raw))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException(
                            "нет парсера для площадки " + raw.get("platform")));
            posts.add(parser.parse(raw));
        }

        PageAnalyzer analyzer = new PageAnalyzer();
        List<Post> unique = analyzer.deduplicate(posts);
        ReportWriter report = new ConsoleReport(out);
        report.writeSummary(posts.size(), posts.size() - unique.size());

        // раскладываем посты по страницам в порядке появления
        Map<String, Page> pages = new LinkedHashMap<>();
        for (Post post : unique) {
            pages.computeIfAbsent(post.getPage(), Page::new).addPost(post);
        }
        for (Map<String, Object> raw : rawSnaps) {
            Page page = pages.get((String) raw.get("page"));
            if (page != null) {
                page.addSnapshot(new FollowerSnapshot(page.getName(),
                        LocalDate.parse((String) raw.get("date")),
                        ((Number) raw.get("count")).intValue()));
            }
        }

        for (Page page : pages.values()) {
            Page.FollowerChange change = page.followerChange();
            if (change == null) {
                report.writeSkipped(page, "нет снимков подписчиков");
                continue;
            }
            // для ER берем число подписчиков на конец периода
            if (change.last == 0) {
                report.writeSkipped(page, "подписчиков 0");
                continue;
            }
            Map<String, OptionalDouble> values = new LinkedHashMap<>();
            for (Metric metric : metrics) {
                values.put(metric.name(),
                        metric.calculate(page.getPosts(), change.last));
            }
            report.writePage(page, change, values,
                    analyzer.topPosts(page.getPosts(), change.last, TOP_K),
                    analyzer.bestTime(page.getPosts(), change.last));
        }
    }

    private static String read(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
