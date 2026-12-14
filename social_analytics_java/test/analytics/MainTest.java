package analytics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainTest {
    private static final String TG_POST = "{\"platform\": \"telegram\", "
            + "\"page\": \"rival_tg\", \"id\": 1, \"date\": \"2026-10-06T12:30\", "
            + "\"reactions\": 20, \"replies\": 10, \"forwards\": 0, \"views\": 300}";

    private static String run(Path dataDir) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        Main.run(dataDir, new PrintStream(buffer, true, "UTF-8"));
        return buffer.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private static Path data(Path dir, String posts, String followers)
            throws IOException {
        Files.writeString(dir.resolve("posts.json"), posts);
        Files.writeString(dir.resolve("followers.json"), followers);
        return dir;
    }

    @Test
    void outputMatchesPythonVersion() throws IOException {
        // эталон тот же, что и в тестах версии на python
        String expected = Files.readString(Paths.get(
                "../social_analytics/tests/expected_output.txt"),
                StandardCharsets.UTF_8).replace("\r\n", "\n");
        assertEquals(expected, run(Paths.get("../social_analytics/data")));
    }

    @Test
    void pageWithoutSnapshotsIsSkipped(@TempDir Path dir) throws IOException {
        String out = run(data(dir, "[" + TG_POST + "]", "[]"));
        assertTrue(out.contains("Страница rival_tg: нет снимков подписчиков, "
                + "показатели не считаются"));
    }

    @Test
    void zeroFollowersAreSkipped(@TempDir Path dir) throws IOException {
        String out = run(data(dir, "[" + TG_POST + "]", "[{\"page\": "
                + "\"rival_tg\", \"date\": \"2026-10-01\", \"count\": 0}]"));
        assertTrue(out.contains(
                "Страница rival_tg: подписчиков 0, показатели не считаются"));
    }
}
