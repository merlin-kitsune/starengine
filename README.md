# StarEngine

**English** | [中文](README_ZH.md)

`starengine` is the shared engine library used by the **Astral Dice** mod family.

[Astral Dice](https://github.com/merlin-kitsune/astral_dice) and its addons use the same platform APIs.

---

## 1. Core design constraints

These three constraints explain the repository layout.

### 1.1 The library adds no gameplay registry content

Items, effects, data components and capabilities all stay in the consumer mod. The library adds no gameplay registry content, so a library update does not change the owner of a `ResourceLocation` and cannot corrupt saves or break data pack references.

### 1.2 Across MC versions, share source, not artifacts

Forge 1.20.1 uses Java 17, NeoForge 1.21.1 uses Java 21, and NeoForge 26.1.2 uses Java 25. Each subproject compiles the shared source with its own toolchain.

```
common/src/main/java        <- shared source directory (NOT a Gradle subproject)
neoforge-1.21.1/            <- platform subproject: Java 21 - Mojmap + Parchment - ModDevGradle 2.0.141
forge-1.20.1/               <- platform subproject: Java 17 - reobf(SRG) - ModDevGradle Legacy 2.0.144
neoforge-26.1.2/            <- platform subproject: Java 25 - Mojmap (no Parchment) - ModDevGradle 2.0.147
```

Every platform subproject adds `sourceSets.main.java.srcDir('../common/src/main/java')`, so the shared source is compiled three times and each platform produces one jar.

### 1.3 Two hard constraints on the shared source

Sources under `common` must compile on every platform:

| Constraint | Reason | Enforced by |
|---|---|---|
| No Java 21-only syntax (record patterns / switch patterns / `SequencedCollection`, ...) | the same source is compiled by a Java 17 toolchain | a `forge-1.20.1` compile failure |
| Only APIs that exist in all supported MC versions with identical signatures | the platform API surfaces differ | a compile failure on any platform |

**Version divergences stay inside the platform subprojects**, with one copy of each diverging class. Current divergences:

| Divergence | neoforge-1.21.1 | forge-1.20.1 | neoforge-26.1.2 |
|---|---|---|---|
| Client frame delta / render params | `DeltaTracker` + `GuiGraphics` | `float partialTick` + `GuiGraphics` | `DeltaTracker` + `GuiGraphicsExtractor` |
| Effect instance type | `Holder<MobEffect>` | `MobEffect` | `Holder<MobEffect>` |
| Custom data keys | `DataComponent` (vanilla component system) | `ItemDataKey` (Forge extension point) | `DataComponent` |
| Accessory integration | vanilla/NeoForge capability | `CuriosCompat` adapter (**compile-time only**, not a prerequisite) | vanilla/NeoForge capability |
| Identifier class | `ResourceLocation` | `ResourceLocation` | `Identifier` (renamed in 26.1) |
| Entity tag test | `EntityType#is(TagKey)` | `EntityType#is(TagKey)` | `EntityType#builtInRegistryHolder().is(TagKey)` |

The last two rows are absorbed by `platform/LoaderTags#isBoss(Entity)`; the shared source does not see them.

---

## 2. How loader differences are contained (shims)

The shared source contains no loader imports or calls. Each difference is absorbed by a shim under `platform/`:

| Shim | Purpose |
|---|---|
| `platform/LoaderEvent` | Shared events extend the native event base class through a platform adapter. |
| `platform/LoaderTags` | Resolves `c:bosses` and handles the `Identifier` rename in 26.1.2. |

The shared source contains no loader package names. `Rarity`, the only class that carried a Javadoc link to `net.neoforged.fml.common.asm.enumextension.EnumProxy`, moved to the consumer mod in `26.4-SNAPSHOT.17`. Adding a platform means adding a subproject with the same shim set: an entry point, `ActionBarManager`, an economy storage, `EffectTimerAccess`, `ModEffectRemoval`, the two platform shims and, where needed, `ItemDataKey` and an accessory adapter; `AstralRarities` is now consumer-side and no longer shipped by the library.

---

## 3. Configuration: the config file stays in the consumer; the library exposes a value snapshot

The consumer owns the configuration screen, schema and `config/astral_dice-common.toml`. It passes a snapshot from `ForgeConfigSpec` or `ModConfigSpec` to the library.

```
library (shared, common/)                              consumer (per platform)
GameplayConfigValues (plain value-snapshot record)     config/ModCommonConfig (ModConfigSpec / ForgeConfigSpec)
GameplayConstants.applyConfig(GameplayConfigValues)    -> registers the config during @Mod construction and pushes a fresh snapshot on load/reload
```

- The library does not read the config file, hold a config schema or provide a config GUI. It declares which gameplay values are configurable (the record fields) and how to apply them (`applyConfig`).
- After registering its own config, the consumer packs the current values into `GameplayConfigValues` and pushes them to `GameplayConstants`. No restart is needed after a config change: the `GameplayConstants` fields are non-final runtime reads.
- `GameplayConfigValues` covers the starter guide, action bar duration and fade, and firearm damage. The host supplies party relations through `PartyApi`.
- `common` contains no loader import and no third-party config library. On the three FML platforms the only required prerequisite is the loader itself.
- **The record fields are the contract.** The consumer constructs the record positionally, so adding, removing or reordering fields fails at compile time. Adjusting configurable entries requires updating both sides.

---

## 4. Building and publishing

```bash
# Build all three platforms (jar only; no automatic modpack push, see §4.3)
./gradlew build

# Build a single platform
./gradlew :neoforge-1.21.1:build
./gradlew :forge-1.20.1:build
./gradlew :neoforge-26.1.2:build

# Publish to the local Maven repository so the consumer's modImplementation can resolve it
./gradlew publishToMavenLocal
```

### 4.1 Publish coordinates

| Platform | Coordinate | Published artifact |
|---|---|---|
| NeoForge 1.21.1 | `com.merlinkitsune.starengine:starengine-neoforge-1.21.1:<lib_version>` | `jar` (Mojmap; no remapping) |
| Forge 1.20.1 | `com.merlinkitsune.starengine:starengine-forge-1.20.1:<lib_version>` | `reobfJar` (**production SRG jar**) |
| NeoForge 26.1.2 | `com.merlinkitsune.starengine:starengine-neoforge-26.1.2:<lib_version>` | `jar` (Mojmap; no remapping) |

All three platforms share one `lib_version`. Use the value from the platform's `gradle.properties` in this checkout.

**Forge must publish `reobfJar`, not `jar`.** The consumer's MDG LegacyForge remaps the production SRG jar to dev Mojmap names during resolution. An un-reobfuscated dev jar makes the production environment throw `NoSuchFieldError` because the member names are Mojmap.

### 4.2 How the consumer integrates

Set `starengine_version` in the consumer's `gradle.properties` to the library's `lib_version`.

```groovy
// NeoForge 1.21.1
repositories { mavenLocal() }
dependencies {
    implementation "com.merlinkitsune.starengine:starengine-neoforge-1.21.1:${starengine_version}"
}

// Forge 1.20.1
repositories { mavenLocal() }
dependencies {
    modImplementation "com.merlinkitsune.starengine:starengine-forge-1.20.1:${starengine_version}"
}

// NeoForge 26.1.2
repositories { mavenLocal() }
dependencies {
    implementation "com.merlinkitsune.starengine:starengine-neoforge-26.1.2:${starengine_version}"
}
```

The library is published to **mavenLocal** for development; there is no remote Maven. A consumer clones this repository and runs `./gradlew publishToMavenLocal` (for CI, see §4.4). Players download release jars from CurseForge (§4.3).

Dependency declarations in the consumer:

| Platform | Declaration |
|---|---|
| NeoForge 1.21.1 / 26.1.2 | `neoforge.mods.toml` with `type="required"` |
| Forge 1.20.1 | `mods.toml` with `mandatory=true` |

Example (NeoForge):

```toml
[[dependencies.<mod_id>]]
    modId="starengine"
    type="required"
    versionRange="[${starengine_version},27.2-alpha)"
    ordering="AFTER"
    side="BOTH"
```

Forge uses `mandatory=true` in place of `type="required"` and keeps the same version range.

The development build requires at least the pinned library version and excludes versions starting at `27.2-alpha`. Check the platform suffix as well as the range when selecting a library JAR.

### 4.3 Distribution and installation

`build` collects standalone library JARs under `build/libs` in this checkout. It leaves modpack directories untouched.

Distribution channels:

| Channel | Jar download | Notes |
|---|---|---|
| GitHub Releases | no | source archives only |
| [CurseForge `1755415`](https://www.curseforge.com/projects/1755415) | yes | the only store; Modrinth publishing was permanently dropped on 2026-10-23 |

Install the standalone StarEngine jar that matches your Astral Dice platform.

| Consumer line | Library delivery | Player installation |
|---|---|---|
| neoforge-1.21.1 | no JarJar; `implementation` dependency | install `starengine-neoforge-1.21.1-<version>.jar` in `mods/` |
| forge-1.20.1 | no JarJar; `modImplementation` dependency | install `starengine-forge-1.20.1-<version>.jar` (production SRG jar) in `mods/` |
| neoforge-26.1.2 | `implementation` dependency | Install `starengine-neoforge-26.1.2-<version>.jar` with the mod. |

If you need a jar for A/B testing, build it from source (`./gradlew build`, see §4); do not expect one on the GitHub Release page.

### 4.4 CI / automatic releases (GitHub Actions)

GitHub Releases carry source code only. CI checks all three platforms without storing build artifacts on GitHub. If a release is a draft, is immutable or contains an uploaded asset, the source update stops for inspection. Jar downloads are published on CurseForge (§4.3).

The repository is hosted at <https://github.com/merlin-kitsune/StarEngine>. The workflow `.github/workflows/build.yml` follows the Astral Dice release convention:

| Trigger | Behaviour |
|---|---|
| Push to `next`, PR or development snapshot | Build all three jars and validate them offline. Snapshots cannot be published. |
| New stable version on `main` | Tag the full version, create a source-only GitHub Release and upload the three jars to CurseForge project 1755415. An existing tag on this commit allows a source update without a second upload. A tag on another commit stops publication. |
| Push a numeric tag matching the source version | Publish source automatically for stable tags only. For pre or rc, keep the commit local unless explicitly authorized. To publish source, manually select the matching tag and enable `release_apply`. CurseForge requires separate approval. |
| Manual run | Run build checks by default. Select the matching version tag for any manual publication. Set `release_apply` for GitHub source, `cf_apply` for CurseForge files, or both. Set `cf_only` to comma-separated platform directories or leave it empty for all three. |

After building, run `python tools/curseforge_upload.py --dry-run` with Python 3.11 or later. Stable versions use two or three numeric components. Numbered alpha, beta, rc and pre versions require manual publication. CI needs `CURSEFORGE_TOKEN` to upload. After a partial failure, check the returned file IDs and project files before retrying only the missing platforms.

**The consumer's CI depends on this library.** Astral Dice's `build.yml` checks this repository out and runs `./gradlew publishToMavenLocal` before building itself, because the library has no remote Maven. Both versions must match (consumer `starengine_version` and library `lib_version`); otherwise the consumer's CI fails at dependency resolution. The checkout is pinned by commit SHA in the consumer's `build.yml` `ref:` line and must point at the commit whose three `gradle.properties` files carry the consumer's pin. Every library bump must update that line. Until the library commit is pushed, the consumer's CI cannot check it out (local builds are unaffected).

---

## 5. Repository contents

| Source directory | Contents |
|---|---|
| `common/src/main/java` | Shared `api/`, party services, combat, targeting, events, and wallets. `platform/` defines loader interfaces. |
| `forge-1.20.1/src/main/java` | `ForgePlatform`, Forge wallet storage, item data keys, Curios support, and client rendering. |
| `neoforge-1.21.1/src/main/java` | `NeoForgePlatform`, NeoForge wallet storage, effect timers, and rendering. |
| `neoforge-26.1.2/src/main/java` | Platform implementation for 26.1.2, `AstralEvent` adaptation, and rendering with `GuiGraphicsExtractor`. |

`StarEngineLib` is the `@Mod` entry point on each platform. It installs wallet storage and uses `RegisterCommandsEvent` to register `/starcoin`. Gameplay content stays in the consumer.

---

### 5.1 Party access for addons

Call `PartyApi.find(server)` or `AstralDiceApi.parties(server)` on the server thread. If the host is absent or the overworld is unavailable, both return an empty optional. The host attaches a single service to each save. Addons only need the public API and the matching loader build.

```java
import com.merlinkitsune.starengine.api.party.PartyApi;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

static boolean inviteTeammate(ServerPlayer leader, ServerPlayer guest) {
    MinecraftServer server = ((ServerLevel) leader.level()).getServer();
    var api = PartyApi.find(server);
    if (api.isEmpty()) return false;
    var team = api.get().teamOf(leader.getUUID());
    return team.isPresent()
            && api.get().invite(leader, team.get().id(), guest.getUUID()).success();
}
```

- `teamOf`, `team`, `teams`, `memberName` and `invitations` cover offline members, names and outstanding offers. Retain only immutable snapshots across ticks. Team UUIDs survive leadership changes and rerolls.
- `relation` distinguishes self, ally, neutral, temporary combat and a declaration. Use `friendly` or `hostile` for simple decisions. `declarations` and `encounters` expose the underlying records, including any temporarily suppressed by membership.
- Use `PartyApi.sameTeam` for gameplay. The host installs the resolver once. Before installation, separate players are neutral and no party roster is available. A registered companion can still resolve its owner.
- `execute(actor, command)` uses the current server player and expected party UUID. Operations share the GUI's checks. FTB Teams, OPAC and vanilla are invite sources only. Each recipient must accept via `respond`. Only the server can generate a name.
- `listen` returns an independent, closable subscription to committed commands and the start and end of personal combat. Schedule follow-up commands for a later tick. Close subscriptions when the addon detaches and look up the service again in the next world.

### 5.2 Companions and the community terminal

These APIs require both StarEngine and Astral Dice `2.0.0-pre.2`. If an updated library might be paired with an older host, check `AstralDiceApi.supportsCompanionsAndResearch()` first. Perform gameplay operations on the server thread.

- Call `PartyApi.registerCompanion(type, owner, true)` to inherit the owner's temporary encounters. Omitting the third argument preserves the existing policy. Companions occupy no party seats.
- `AstralDiceApi.entityActions()` describes targeting rules and previews or executes sign skills, effect cards and combat card installation. Pass a live inventory stack. The host consumes it on success. A scheduled projectile may still miss.
- `companionResources()` manages individual layers, owner-authorized Token budgets and Starlight exchange. Use `globalEvents()` to provide loaded companions, request a draw or select a candidate.
- `research()` provides built-in topics, materials, progress, effective permissions and terminal sessions. Call `registerResearchProject` with the project's tasks, prerequisites and rewards before the host freezes content. Project and task IDs are save keys. Addon projects appear in a terminal with an empty flash slot.

## 6. Versions and compatibility

- The `next` branch uses `<year>.<quarter>-SNAPSHOT.<number>`. All three platforms share a `lib_version`. Each `mod_version` includes the loader and Minecraft version.
- Stable releases use semantic versioning. Breaking changes to public APIs require a new major version.
- See section 4.2 for dependency coordinates and loader constraints. Each platform compiles the shared sources independently. Review the [changelog](CHANGELOG.md) for API changes before updating.

---

## 7. License

**GPL-3.0-only** (version 3 only, not "any later version") for the source code - see [LICENSE](LICENSE), whose GPL body is followed by a short "Project licensing notes" block.

Every release from `1.0.0` through `1.0.12`, plus the already distributed `1.1.0-pre.1` / `1.1.0-pre.2` builds, remains under the **MIT License**; that grant is irrevocable, and the MIT text is the `LICENSE` file at the corresponding release tag. The working tree no longer ships a separate MIT file.
