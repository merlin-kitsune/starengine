"""Run wallet arithmetic against the actual three StarEngine jars. Requires a JDK 25+.
By default, Minecraft players and storage are simulated. Pass --nbt for additional
checks with real mapped NBT and the platform storage implementations. No game starts.
"""
from pathlib import Path
import argparse
import os
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
PLAYER = """package net.minecraft.world.entity.player;
import java.util.UUID;
public record Player(UUID id) {
    public UUID getUUID() { return id; }
    public UUID m_20148_() { return id; } // Forge 1.20.1 production name
}
"""
SERVER = "package net.minecraft.server; public class MinecraftServer {}"
TEST = """import com.merlinkitsune.starengine.economy.EconomyStorage;
import com.merlinkitsune.starengine.economy.StarEngineEconomy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.MinecraftServer;
import java.util.*;

public class WalletTest implements EconomyStorage {
    private boolean available = true;
    private boolean unreadable, probeFails;
    private int invalidResponse;
    private UUID malformed;
    private int writes;
    private final Map<UUID, Long> balances = new HashMap<>();

    public boolean isAvailable() {
        if (probeFails) throw new IllegalStateException("storage probe failed");
        return available;
    }
    public long getBalance(Player player) {
        if (unreadable) throw new IllegalStateException("offline");
        return balances.getOrDefault(player.getUUID(), 0L);
    }
    public OptionalLong readBalance(Player player) {
        if (!player.getUUID().equals(malformed)) return EconomyStorage.super.readBalance(player);
        return switch (invalidResponse) {
            case 1 -> OptionalLong.of(-1);
            case 2 -> null;
            case 3 -> throw new IllegalStateException("invalid read");
            default -> OptionalLong.empty();
        };
    }
    public void writeBalance(Player player, long value) {
        if (value < 0) throw new AssertionError("negative write");
        balances.put(player.getUUID(), value);
        writes++;
    }
    public long readOfflineBalance(MinecraftServer server, UUID id) { throw new AssertionError(); }
    public String readOfflineName(MinecraftServer server, UUID id) { throw new AssertionError(); }

    private static void check(boolean result) {
        if (!result) throw new AssertionError();
    }

    public static void main(String[] args) {
        new WalletTest().run();
    }

    private void reject(Player bad, Player other) {
        check(StarEngineEconomy.tryGetBalance(bad).isEmpty());
        for (long amount : new long[] {0L, 1L}) {
            check(!StarEngineEconomy.deposit(bad, amount));
            check(!StarEngineEconomy.withdraw(bad, amount));
            check(!StarEngineEconomy.transfer(bad, other, amount));
            check(!StarEngineEconomy.transfer(other, bad, amount));
        }
        check(writes == 0);
    }

    private void run() {
        Player payer = new Player(UUID.randomUUID());
        Player payee = new Player(UUID.randomUUID());
        check(StarEngineEconomy.tryGetBalance(payer).isEmpty());
        StarEngineEconomy.installStorage(this);
        check(StarEngineEconomy.tryGetBalance(null).isEmpty());
        check(StarEngineEconomy.tryGetBalance(payer).orElseThrow() == 0);
        available = false;
        check(StarEngineEconomy.tryGetBalance(payer).isEmpty() && StarEngineEconomy.getBalance(payer) == 0);
        check(!StarEngineEconomy.deposit(payer, 1) && !StarEngineEconomy.transfer(payer, payee, 1));
        available = true;
        probeFails = true;
        reject(payer, payee);
        probeFails = false;
        unreadable = true;
        reject(payer, payee);
        unreadable = false;
        balances.put(payer.getUUID(), -1L);
        check(StarEngineEconomy.tryGetBalance(payer).isEmpty() && !StarEngineEconomy.deposit(payer, 3));
        balances.put(payer.getUUID(), 10L);
        check(StarEngineEconomy.tryGetBalance(payer).orElseThrow() == 10L);
        check(!StarEngineEconomy.transfer(payer, new Player(payer.getUUID()), 1) && writes == 0);

        check(StarEngineEconomy.withdraw(payer, 0) && writes == 0);
        balances.put(payee.getUUID(), 7L);
        for (invalidResponse = 0; invalidResponse < 4; invalidResponse++) {
            malformed = payee.getUUID();
            reject(payee, payer);
            malformed = payer.getUUID();
            reject(payer, payee);
        }
        check(writes == 0 && getBalance(payer) == 10 && getBalance(payee) == 7);
        malformed = null;

        long max = Long.MAX_VALUE;
        long[] values = {0, 1, 2, 8, 9, max / 2, max - 9, max - 2, max - 1, max};
        long[] amounts = {Long.MIN_VALUE, -1, 0, 1, 2, 9, max / 2, max - 1, max};
        int deposits = 0, transfers = 0;
        for (long to : values) for (long amount : amounts) {
            boolean fits = amount >= 0 && amount <= max - to;
            balances.put(payee.getUUID(), to);
            writes = 0;
            check(StarEngineEconomy.deposit(payee, amount) == fits);
            check(getBalance(payee) == (fits ? to + amount : to));
            check(writes == (fits && amount > 0 ? 1 : 0));
            deposits++;
            for (long from : values) {
                balances.put(payer.getUUID(), from);
                balances.put(payee.getUUID(), to);
                writes = 0;
                boolean ok = fits && from >= amount;
                check(StarEngineEconomy.transfer(payer, payee, amount) == ok);
                check(getBalance(payer) == (ok ? from - amount : from));
                check(getBalance(payee) == (ok ? to + amount : to));
                check(writes == (ok && amount > 0 ? 2 : 0));
                transfers++;
            }
        }
        System.out.println("PASS read status, same account, " + deposits + " deposits and " + transfers + " transfers");
    }
}
"""


def run(line, folder):
    props = (ROOT / line / "gradle.properties").read_text(encoding="utf-8")
    version = next(row.split("=", 1)[1].strip() for row in props.splitlines() if row.startswith("lib_version="))
    jar = ROOT / "build/libs" / f"starengine-{line}-{version}.jar"
    if not jar.is_file():
        raise FileNotFoundError(f"Build StarEngine first. Missing {jar}")
    work = folder / line
    work.mkdir()
    files = []
    for name, text in (("Player", PLAYER), ("MinecraftServer", SERVER), ("WalletTest", TEST)):
        path = work / (name + ".java")
        path.write_text(text, encoding="utf-8")
        files.append(path)
    print(line, flush=True)
    subprocess.run(["javac", "-proc:none", "-encoding", "UTF-8", "-d", work, "-cp", jar, *files], check=True)
    subprocess.run(["java", "-cp", os.pathsep.join(map(str, (work, jar))), "WalletTest"], check=True)


MAPPED = """
allprojects { p ->
    p.plugins.withId("java") {
        p.tasks.register("exportWalletTestClasspath") {
            def main = p.sourceSets.main
            def tools = p.javaToolchains.compilerFor(p.java.toolchain)
            dependsOn p.tasks.named("compileJava")
            doLast {
                def out = new File(p.findProperty("walletTestOutput"), p.name)
                new File(out, "mapped.cp").setText((main.output.classesDirs + main.compileClasspath).asPath, "UTF-8")
                new File(out, "jdk").setText(tools.get().executablePath.asFile.parent, "UTF-8")
            }
        }
    }
}
"""
NBT = """import com.merlinkitsune.starengine.economy.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import java.util.*;
public class RealWalletNbt {
    static final Player a = new Player(), b = new Player();
    static final String ROOT = "starengine", WALLET = "star_coin_wallet", KEY = "balance";
    static int cases;
    static void verify(long expected) {
        var tag = b.getPersistentData();
        var before = tag.copy();
        var payer = a.getPersistentData().copy();
        if (StarEngineEconomy.tryGetBalance(b).orElse(-1) != expected) throw new AssertionError("read " + tag);
        boolean valid = expected >= 0;
        if (StarEngineEconomy.deposit(b, 0) != valid || StarEngineEconomy.withdraw(b, 0) != valid
                || StarEngineEconomy.transfer(a, b, 0) != valid || StarEngineEconomy.transfer(b, a, 0) != valid)
            throw new AssertionError("zero amount " + tag);
        if (!valid && (StarEngineEconomy.deposit(b,1) || StarEngineEconomy.withdraw(b,1)
                || StarEngineEconomy.transfer(a,b,1) || StarEngineEconomy.transfer(b,a,1))) throw new AssertionError("wrote");
        if (!tag.equals(before) || !a.getPersistentData().equals(payer)) throw new AssertionError("mutated");
        cases++;
    }
    public static void main(String[] args) {
        StarEngineEconomy.installStorage(new STORAGE());
        CompoundTag fund = new CompoundTag(), m = new CompoundTag();
        a.getPersistentData().put(ROOT, m);
        m.put(WALLET,fund);
        fund.putLong(KEY, 100L);
        var root = b.getPersistentData();
        verify(0);
        root.putString(ROOT, "bad"); verify(-1);
        var mod = new CompoundTag(); root.put(ROOT, mod); verify(0);
        mod.putInt(WALLET, 5); verify(-1);
        var wallet = new CompoundTag(); mod.put(WALLET, wallet); verify(0);
        wallet.putString(KEY,"60"); verify(-1);
        wallet.put(KEY, new CompoundTag()); verify(-1);
        wallet.putDouble(KEY,7.75); verify(-1);
        wallet.putFloat(KEY,0f); verify(-1);
        wallet.putLong(KEY,-5L); verify(-1);
        wallet.putLong(KEY,0L); verify(0);
        wallet.putByte(KEY,(byte)7); verify(7);
        wallet.putShort(KEY,(short)16); verify(16);
        wallet.putInt(KEY,1024); verify(1024);
        wallet.putLong(KEY,Long.MAX_VALUE); verify(Long.MAX_VALUE);
        if (StarEngineEconomy.deposit(b, 1) || StarEngineEconomy.transfer(a,b,1)) throw new AssertionError("overflow");
        verify(Long.MAX_VALUE);
        System.out.println("PASS real platform storage with real NBT and synthetic player: " + cases + " cases");
    }
}
"""


def mapped(lines, folder):
    script = folder / "wallet.gradle"
    script.write_text(MAPPED, encoding="utf-8")
    tasks = [f":{line}:exportWalletTestClasspath" for line in lines]
    subprocess.run(["bash", "gradlew", "--offline", "--no-configuration-cache", "--console=plain",
                    "-I", script, f"-PwalletTestOutput={folder.as_posix()}", *tasks], cwd=ROOT, check=True)
    for line in lines:
        work = folder / line
        target = work / "mapped"
        target.mkdir()
        tools = Path((work / "jdk").read_text(encoding="utf-8"))
        cp = str(target) + os.pathsep + (work / "mapped.cp").read_text(encoding="utf-8")
        player = target / "Player.java"
        main = target / "RealWalletNbt.java"
        player.write_text("""package net.minecraft.world.entity.player;
import net.minecraft.nbt.CompoundTag;
public class Player {
    private final CompoundTag data = new CompoundTag();
    private final java.util.UUID id = java.util.UUID.randomUUID();
    public CompoundTag getPersistentData() { return data; }
    public java.util.UUID getUUID() { return id; }
}
""", encoding="utf-8")
        storage = "ForgeEconomyStorage" if line.startswith("forge") else "NeoForgeEconomyStorage"
        main.write_text(NBT.replace("STORAGE", storage), encoding="utf-8")
        print(line, flush=True)
        for tool, args in (("javac", ["-proc:none", "-encoding", "UTF-8", "-d", target, main, player]),
                           ("java", ["-ea", "RealWalletNbt"])):
            argfile = target / (tool + ".args")
            # Argument files keep the mod development classpath under the Windows command length limit.
            params = ['"' + str(value).replace(os.sep, "/") + '"' for value in ["-cp", cp, *args]]
            argfile.write_text("\n".join(params), encoding="utf-8")
            subprocess.run([tools / (tool + (".exe" if os.name == "nt" else "")), "@" + str(argfile)],
                           cwd=target, check=True)


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("--nbt", action="store_true", help="also test mapped platform storage with real NBT")
    options = cli.parse_args()
    platforms = ("forge-1.20.1", "neoforge-1.21.1", "neoforge-26.1.2")
    with tempfile.TemporaryDirectory(prefix="starengine-economy-") as tmp:
        for platform in platforms:
            run(platform, Path(tmp))
        if options.nbt:
            mapped(platforms, Path(tmp))
