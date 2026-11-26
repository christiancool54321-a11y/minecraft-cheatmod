import com.example.cheatmenu.core.*;
import java.nio.file.*;
import java.util.*;

public class Test {
    static List<String> commands = new ArrayList<>();
    static Object player = new Object();

    public static void main(String[] a) throws Exception {
        Path dir = Files.createTempDirectory("cm");
        Files.createDirectories(dir.resolve("modules"));
        Files.writeString(dir.resolve("modules/superjump.module"),
            "name=Mega Jump\ncategory=MOVEMENT\ndescription=Test attr\ntype=attribute\nattribute=minecraft:jump_strength\ndefault=0.42\nvalue=2\nmin=0.42\nmax=10\nstep=0.5\n");
        Files.writeString(dir.resolve("modules/creativefly.module"),
            "name=Creative Combo\ncategory=CHEATS\ntype=command\non_enable=gamemode creative|say hi\non_disable=gamemode survival\n");
        Files.writeString(dir.resolve("modules/bad.module"), "name=Broken\ntype=nonsense\n");

        Platform p = fake(dir);
        CheatMenu.init(p);
        System.out.println("modules: " + CheatMenu.registry.all().size());
        Map<Category,Integer> counts = new TreeMap<>();
        for (CheatModule m : CheatMenu.registry.all()) counts.merge(m.category, 1, Integer::sum);
        System.out.println(counts);
        if (CheatMenu.registry.find("Mega Jump") == null || CheatMenu.registry.find("Creative Combo") == null) throw new RuntimeException("module files not loaded");
        if (CheatMenu.registry.find("Broken") != null) throw new RuntimeException("bad module loaded");

        // enable everything toggleable, run 100 ticks, trigger every action
        for (CheatModule m : CheatMenu.registry.all()) { if (!m.isAction()) CheatMenu.toggle(m); }
        for (int i = 0; i < 200; i++) CheatMenu.tick();
        for (CheatModule m : CheatMenu.registry.all()) { if (m.isAction() && !m.name.equals("Reload Addons")) CheatMenu.toggle(m); }
        for (CheatModule m : CheatMenu.registry.all()) m.isEnabled();
        // scroll + settings
        CheatModule fly = CheatMenu.registry.find("Fly"); double before = fly.n("Speed"); fly.setting("Speed").adjust(1);
        if (fly.n("Speed") <= before) throw new RuntimeException("adjust failed");
        // new world: re-apply
        player = new Object(); commands.clear();
        for (int i = 0; i < 400; i++) CheatMenu.tick();
        System.out.println("re-applied commands after respawn: " + commands.size());
        // panic then reload addons
        CheatMenu.panic(p);
        for (CheatModule m : CheatMenu.registry.all()) if (m.isEnabled()) throw new RuntimeException(m.name + " still on");
        int n = AddonManager.reload(CheatMenu.registry, p);
        System.out.println("addon modules after reload: " + n);
        // menu rendering with a fake Gfx
        MenuModel.Gfx g = new MenuModel.Gfx() {
            public void fill(int a,int b,int c,int d,int e){} public void text(String s,int x,int y,int c){}
            public int textWidth(String s){return s.length()*6;} public int width(){return 640;} public int height(){return 360;}
            public void tooltip(String s,int x,int y){}
        };
        MenuModel menu = CheatMenu.menu;
        menu.render(g, 100, 100);
        menu.click(60, 30, 0);          // a tab
        menu.render(g, 100, 100);
        menu.click(200, 60, 1);         // right click: select
        menu.render(g, 100, 100);
        menu.scroll(200, 60, 1);
        menu.click(200, 60, 0);
        System.out.println("pending cmds: " + Cmd.pending());
        System.out.println("ALL OK");
    }

    static Platform fake(Path dir) {
        return new Platform() {
            public boolean ready(){return true;} public Object playerRef(){return player;} public Path configDir(){return dir;}
            public double x(){return 1;} public double y(){return 64;} public double z(){return 1;}
            public double vx(){return 0;} public double vy(){return -0.5;} public double vz(){return 0;}
            public void setVelocity(double x,double y,double z){}
            public float yaw(){return 10;} public float pitch(){return 0;} public void setRotation(float y,float p){}
            public boolean onGround(){return false;} public boolean inWater(){return true;} public boolean inLava(){return false;}
            public boolean climbing(){return true;} public boolean gliding(){return true;} public boolean horizontalCollision(){return true;}
            public boolean sneaking(){return false;} public boolean sprinting(){return false;} public void setSprinting(boolean b){}
            public void setSneakKey(boolean b){} public float forward(){return 1;} public float strafe(){return 0;} public boolean jump(){return true;}
            public float fallDistance(){return 10;} public float health(){return 20;} public float maxHealth(){return 20;} public int food(){return 20;}
            public boolean dead(){return false;} public void respawn(){}
            public boolean creative(){return false;} public void setAllowFlying(boolean b){} public void setFlying(boolean b){} public void setFlySpeed(float s){}
            public void sendOnGround(boolean b){}
            public List<Ent> entities(double r){ return List.of(new Ent(5,"minecraft:zombie",3,64,3,true,true,false,2.5)); }
            public void attack(int id){} public void swing(){} public int lookingAtEntity(){return 5;}
            public boolean isAir(int x,int y,int z){return false;} public void breakBlock(int x,int y,int z){}
            public void setGlowing(int id, boolean g){}
            public void addEffect(String id,int a){} public void removeEffect(String id){}
            public void command(String c){ commands.add(c); } public void localMessage(String m){ System.out.println("  [msg] " + m); }
            public int fps(){return 120;} public long dayTime(){return 6000;}
        };
    }
}
