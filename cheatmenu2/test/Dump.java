import com.example.cheatmenu.core.*;
import java.nio.file.*;
import java.util.*;

public class Dump {
    static String q(String s){ return "\"" + s.replace("\\","\\\\").replace("\"","\\\"") + "\""; }
    public static void main(String[] a) throws Exception {
        Path dir = Files.createTempDirectory("dump");
        CheatMenu.init(Test.fake(dir));
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (CheatModule m : CheatMenu.registry.all()) {
            String d = m.description;
            boolean cmd = d.contains("(command, needs cheats/op)");
            d = d.replace(" (command, needs cheats/op)", "");
            String kind = m.isAction() ? "button" : m.hasHud() ? "hud" : cmd ? "command" : "client";
            String range = "";
            for (Setting s : m.settings) if (!s.bool) { range = s.name + " " + s.display() + " (" + com.example.cheatmenu.core.BuiltinModules.fmt(s.min) + "–" + com.example.cheatmenu.core.BuiltinModules.fmt(s.max) + ")"; break; }
            if (!first) sb.append(","); first = false;
            sb.append("{\"n\":").append(q(m.name)).append(",\"c\":").append(q(m.category.label))
              .append(",\"d\":").append(q(d)).append(",\"k\":").append(q(kind)).append(",\"r\":").append(q(range)).append("}");
        }
        System.out.println(sb.append("]"));
    }
}
