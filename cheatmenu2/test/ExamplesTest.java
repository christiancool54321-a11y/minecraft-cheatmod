import com.example.cheatmenu.core.*;
import java.nio.file.*;
public class ExamplesTest {
    public static void main(String[] a) throws Exception {
        Path dir = Files.createTempDirectory("cm3");
        Files.createDirectories(dir.resolve("modules"));
        try (var s = Files.list(Paths.get("examples/modules"))) { for (Path f : s.toList()) Files.copy(f, dir.resolve("modules").resolve(f.getFileName())); }
        Platform p = Test.fake(dir);
        CheatMenu.init(p);
        for (String n : new String[]{"Mega Jump","PvP Kit","Creative Mode Toggle","Super Speed Effect"}) {
            CheatModule m = CheatMenu.registry.find(n);
            System.out.println(n + " -> " + (m != null ? m.category + (m.isAction() ? " (button)" : "") : "MISSING"));
            if (m == null) throw new RuntimeException("missing " + n);
        }
        Test.commands.clear();
        CheatMenu.toggle(CheatMenu.registry.find("PvP Kit"));
        for (int i = 0; i < 20; i++) CheatMenu.tick();
        System.out.println("PvP Kit sent: " + Test.commands);
    }
}
