import com.example.cheatmenu.core.*;
import java.nio.file.*;

public class AddonTest {
    public static void main(String[] a) throws Exception {
        Path dir = Files.createTempDirectory("cm2");
        Platform p = Test.fake(dir);
        CheatMenu.init(p);
        int base = CheatMenu.registry.all().size();
        System.out.println("before: " + base + "  Moon Jump present: " + (CheatMenu.registry.find("Moon Jump") != null));
        Files.copy(Paths.get(a[0]), dir.resolve("addons/sample-addon.jar"));      // user drops the jar in
        int added = AddonManager.reload(CheatMenu.registry, p);                  // presses "Reload Addons"
        CheatModule mj = CheatMenu.registry.find("Moon Jump");
        System.out.println("after reload: +" + added + "  Moon Jump present: " + (mj != null) + "  source=" + (mj == null ? "-" : mj.source));
        CheatMenu.toggle(mj);
        for (int i = 0; i < 5; i++) CheatMenu.tick();
        System.out.println("addon module enabled and ticking: " + mj.isEnabled());
        Files.delete(dir.resolve("addons/sample-addon.jar"));
        AddonManager.reload(CheatMenu.registry, p);
        System.out.println("after removing jar + reload, Moon Jump present: " + (CheatMenu.registry.find("Moon Jump") != null));
    }
}
