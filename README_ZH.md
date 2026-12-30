# StarEngine

[English](README.md) | **中文**

`starengine` 是 **Astral Dice（星之骰戏）** 系列模组共用的前置库。

供 [星之骰戏](https://github.com/merlin-kitsune/astral_dice) 及其附属模组复用。

---

## 1. 核心设计约束

以下三条约束决定了本仓库的结构。

### 1.1 库不新增玩法注册内容

物品、效果、数据组件与能力全部留在消费方 mod。库不新增玩法注册内容，因此库的更新不会改变任何 `ResourceLocation` 的归属，也不会损坏存档或破坏数据包引用。

### 1.2 跨 MC 版本共享源码，不共享产物

Forge 1.20.1、NeoForge 1.21.1 和 NeoForge 26.1.2 分别使用 Java 17、21 和 25。各子项目使用各自的工具链编译共享源码。

```
common/src/main/java        <- 共享源码目录（不是 Gradle 子项目）
neoforge-1.21.1/            <- 平台子项目：Java 21 - Mojmap + Parchment - ModDevGradle 2.0.141
forge-1.20.1/               <- 平台子项目：Java 17 - reobf(SRG) - ModDevGradle Legacy 2.0.144
neoforge-26.1.2/            <- 平台子项目：Java 25 - Mojmap（无 Parchment）- ModDevGradle 2.0.147
```

各平台子项目都加了 `sourceSets.main.java.srcDir('../common/src/main/java')`，同一份共享源码被编译三次，各产出一个 jar。

### 1.3 共享源码的两条硬约束

`common` 下的源码必须通过每个平台的编译：

| 约束 | 原因 | 由谁强制 |
|---|---|---|
| 不得使用 Java 21 独有语法（record pattern / switch pattern / `SequencedCollection` 等） | 同一份源码要由 Java 17 工具链编译 | `forge-1.20.1` 编译失败 |
| 只能使用所有受支持 MC 版本都存在**且签名一致**的 API | 各平台 API 面不同 | 任一平台编译失败 |

**版本分歧留在平台子项目中**，同名类各写一份。当前分歧：

| 分歧点 | neoforge-1.21.1 | forge-1.20.1 | neoforge-26.1.2 |
|---|---|---|---|
| 客户端帧差/渲染参数 | `DeltaTracker` + `GuiGraphics` | `float partialTick` + `GuiGraphics` | `DeltaTracker` + `GuiGraphicsExtractor` |
| 效果实例类型 | `Holder<MobEffect>` | `MobEffect` | `Holder<MobEffect>` |
| 自定义数据键 | `DataComponent`（原版组件体系） | `ItemDataKey`（Forge 扩展点） | `DataComponent` |
| 饰品集成 | 原版/NeoForge 能力 | `CuriosCompat` 适配器（**仅编译期**，非前置） | 原版/NeoForge 能力 |
| 标识符类 | `ResourceLocation` | `ResourceLocation` | `Identifier`（26.1 起改名） |
| 实体 tag 判定 | `EntityType#is(TagKey)` | `EntityType#is(TagKey)` | `EntityType#builtInRegistryHolder().is(TagKey)` |

最后两行由 `platform/LoaderTags#isBoss(Entity)` 吸收，共享源码不感知。

---

## 2. 加载器差异的收敛方式（shim）

共享源码不含加载器 import 或调用。差异由 `platform/` 下的 shim 吸收：

| shim | 作用 |
|---|---|
| `platform/LoaderEvent` | 共享事件通过平台适配器继承各加载器的事件基类。 |
| `platform/LoaderTags` | 负责解析 `c:bosses`，处理 26.1.2 的 `Identifier` 更名。 |

共享源码里不再有加载器包名。唯一带 `net.neoforged.fml.common.asm.enumextension.EnumProxy` Javadoc 链接的 `Rarity` 已在 `26.4-SNAPSHOT.17` 搬回消费方主模组。新增平台就是新增一个带同一组 shim 的子项目：入口、`ActionBarManager`、经济存储、`EffectTimerAccess`、`ModEffectRemoval`、两个平台 shim，按需再加 `ItemDataKey` 与饰品适配器；`AstralRarities` 现由消费方提供，库不再附带。

---

## 3. 配置：配置文件留在消费方，库只提供值快照

消费方负责配置界面、配置项和 `config/astral_dice-common.toml`，通过 `ForgeConfigSpec` 或 `ModConfigSpec` 生成快照交给库。

```
库（共享，common/）                                    消费方（各平台）
GameplayConfigValues（纯值快照 record）                config/ModCommonConfig（ModConfigSpec / ForgeConfigSpec）
GameplayConstants.applyConfig(GameplayConfigValues)   -> @Mod 构造期注册配置，并在加载/重载时推送新快照
```

- 库不读配置文件、不持有配置 schema、不提供配置 GUI。它只声明哪些玩法数值可配置（record 字段）以及如何应用（`applyConfig`）。
- 消费方注册自己的配置后，把当前值装进 `GameplayConfigValues` 推给 `GameplayConstants`。改完配置不需重启：`GameplayConstants` 的字段是非 final 的运行时读取。
- `GameplayConfigValues` 包含首次赠送手册、动作栏显示与淡出时间，以及枪械伤害开关。队伍关系由宿主通过 `PartyApi` 提供。
- `common` 不含加载器 import，也不含第三方配置库。三条 FML 平台的必需前置只有加载器本身。
- **record 字段即契约。** 消费方按位置构造该 record，增删或改序字段会让消费方编译期失败。调整可配置项必须两侧同步。

---

## 4. 构建与发布

```bash
# 构建三个平台（只产出 jar；不再自动推送到整合包，见 §4.3）
./gradlew build

# 仅构建单平台
./gradlew :neoforge-1.21.1:build
./gradlew :forge-1.20.1:build
./gradlew :neoforge-26.1.2:build

# 发布到本地 Maven，供消费方 modImplementation 解析
./gradlew publishToMavenLocal
```

### 4.1 发布坐标

| 平台 | 坐标 | 发布产物 |
|---|---|---|
| NeoForge 1.21.1 | `com.merlinkitsune.starengine:starengine-neoforge-1.21.1:<lib_version>` | `jar`（Mojmap，无需重映射） |
| Forge 1.20.1 | `com.merlinkitsune.starengine:starengine-forge-1.20.1:<lib_version>` | `reobfJar`（**生产 SRG jar**） |
| NeoForge 26.1.2 | `com.merlinkitsune.starengine:starengine-neoforge-26.1.2:<lib_version>` | `jar`（Mojmap，无需重映射） |

三条线共用一个 `lib_version`。坐标中的版本取自本次检出对应平台的 `gradle.properties`。

**Forge 侧必须发布 `reobfJar`，不能发 `jar`。** 消费方 MDG LegacyForge 在解析期会把生产 SRG jar 重映射为 dev Mojmap 命名。发布未重混淆的 dev jar 会让生产环境因成员名为 Mojmap 而抛 `NoSuchFieldError`。

### 4.2 消费方接入方式

将库的 `lib_version` 写入消费方的 `gradle.properties`，属性名为 `starengine_version`。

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

本库在开发期发布到 **mavenLocal**，没有远程 Maven。消费方 clone 本仓并运行 `./gradlew publishToMavenLocal`（CI 场景见 §4.4）。玩家从 CurseForge 下载发行 jar（§4.3）。

消费方的依赖声明：

| 平台 | 声明方式 |
|---|---|
| NeoForge 1.21.1 / 26.1.2 | `neoforge.mods.toml` 使用 `type="required"` |
| Forge 1.20.1 | `mods.toml` 使用 `mandatory=true` |

示例（NeoForge）：

```toml
[[dependencies.<mod_id>]]
    modId="starengine"
    type="required"
    versionRange="[${starengine_version},27.2-alpha)"
    ordering="AFTER"
    side="BOTH"
```

Forge 使用 `mandatory=true`，保留相同的版本区间。

开发版运行时依赖的下限为消费方锁定的版本，上限为 `27.2-alpha`（不含）。使用不同版本的前置库时，需要检查该范围及对应的平台后缀。

### 4.3 分发与安装

`build` 将独立前置库归集到本工作树的 `build/libs`。整合包目录保持不变。

分发渠道：

| 渠道 | 提供 jar | 说明 |
|---|---|---|
| GitHub Release | 否 | 只有源码归档 |
| [CurseForge `1755415`](https://www.curseforge.com/projects/1755415) | 是 | **唯一商店**；Modrinth 发布链路已于 2026-10-23 永久移除 |

请按星之骰戏的平台安装对应的独立 StarEngine 库。

| 消费方线 | 库的交付方式 | 玩家安装 |
|---|---|---|
| neoforge-1.21.1 | 无 JarJar；`implementation` 依赖 | 把 `starengine-neoforge-1.21.1-<版本>.jar` 放进 `mods/` |
| forge-1.20.1 | 无 JarJar；`modImplementation` 依赖 | 把 `starengine-forge-1.20.1-<版本>.jar`（生产 SRG jar）放进 `mods/` |
| neoforge-26.1.2 | `implementation` 依赖 | 将 `starengine-neoforge-26.1.2-<版本>.jar` 与主模组一起安装。 |

需要独立 jar 做 A/B 测试时，从源码构建（`./gradlew build`，见 §4）；GitHub Release 页不提供 jar。

### 4.4 CI / 自动 Release（GitHub Actions）

GitHub Release 只提供源码。CI 在三线构建后校验生产包。GitHub 不存放构建产物，更新源码发布页时遇到草稿、已锁定的版本或已有附件，会停止并提示检查。jar 下载见 CurseForge（§4.3）。

仓库托管于 <https://github.com/merlin-kitsune/StarEngine>。工作流 `.github/workflows/build.yml` 沿用 Astral Dice 的发布规范：

| 触发 | 行为 |
|---|---|
| 推送到 `next`、PR、开发快照 | 构建三线并离线核验生产包，不发布快照。 |
| 推送到 `main`，三线版本一致且为新的正式版 | 使用完整版本号创建标签，生成仅含源码的 GitHub Release，将三线生产包上传到 CurseForge 项目 1755415。同一提交已有标签时只更新源码发布页，不重复上传。标签指向其他提交时跳过发布。 |
| 推送与源码版本一致的数字开头标签 | 仅正式版自动发布源码。pre、rc 默认只留本地。经明确授权后，选择匹配标签并勾选 release_apply 发布预发布版源码。CurseForge 另行确认。 |
| 手动运行 | 默认仅构建与校验。手动发布请从对应的版本标签运行。`release_apply` 控制 GitHub 源码，`cf_apply` 控制 CurseForge 文件，二者可分别启用。用 `cf_only` 指定平台目录，多个用逗号分隔，留空为三线。 |

本地构建后使用 Python 3.11 或更高版本运行 `python tools/curseforge_upload.py --dry-run`。正式版支持两段或三段数字版本。带编号的 alpha、beta、rc、pre 版本须手动发布。CI 上传需要 `CURSEFORGE_TOKEN`。遇到中断，先核对已返回的文件 ID 和项目内文件，再只补传缺失的平台。

**消费方 CI 依赖本库。** Astral Dice 的 `build.yml` 先 checkout 本仓并运行 `./gradlew publishToMavenLocal`，再构建自身，因为本库没有远程 Maven。两者版本必须对齐（消费方 `starengine_version` 与本库 `lib_version`），否则消费方 CI 断在依赖解析。该 checkout 用提交 SHA 钉死（消费方 `build.yml` 的 `ref:` 行），必须指向「三份 `gradle.properties` 版本号 = 消费方 pin」的提交。库每次 bump 都要同步改该行。库提交尚未推送到远端时，消费方 CI 无法检出（本地不受影响）。

---

## 5. 目录内容

| 源码目录 | 内容 |
|---|---|
| `common/src/main/java` | 统一的 `api/`、队伍服务、战斗、目标选择、事件和钱包。`platform/` 定义跨加载器接口。 |
| `forge-1.20.1/src/main/java` | `ForgePlatform`、Forge 钱包存储、物品数据键、Curios 适配和客户端渲染。 |
| `neoforge-1.21.1/src/main/java` | `NeoForgePlatform`、NeoForge 钱包存储、效果计时与渲染。 |
| `neoforge-26.1.2/src/main/java` | 26.1.2 的 NeoForge 实现、`AstralEvent` 适配和 `GuiGraphicsExtractor` 渲染。 |

各平台的 `StarEngineLib` 通过 `@Mod` 加载，安装钱包存储并通过 `RegisterCommandsEvent` 注册 `/starcoin`。玩法内容由消费方注册。

---

### 5.1 附属接入队伍

在服务端线程调用 `PartyApi.find(server)` 或 `AstralDiceApi.parties(server)`。消费方尚未安装队伍服务或主世界未就绪时返回空值。每份存档只有一套服务。附属只需依赖相应加载器的 StarEngine 公开接口。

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

- `teamOf`、`team`、`teams`、`memberName` 和 `invitations` 可查询离线成员、上次记录的名称和待确认的邀请。跨刻只保留不可变快照。更换队名或转让队长时，队伍 UUID 保持不变。
- `relation` 区分本人、同队、中立、临时敌对和固定敌对。简单判定可以调用 `friendly` 和 `hostile`。`declarations` 和 `encounters` 可以读取原始记录，包括因同队暂时不生效的记录。
- 玩法使用 `PartyApi.sameTeam` 判断同队。宿主仅安装一次解析器。服务就绪前，不同玩家保持中立，队伍名单为空，已登记的随从仍可识别主人。
- `execute(actor, command)` 使用当前在线玩家和预期的队伍 UUID，权限校验与游戏界面一致。FTB Teams、OPAC 与原版计分板只提供邀请名单，受邀者必须通过 `respond` 确认入队。队名由服务端生成。
- `listen` 返回可独立关闭的订阅。队伍操作提交、个人交战开始或结束时会收到通知。需要继续修改时，请安排在下一刻执行。附属停用时关闭订阅，切换存档后重新获取服务。

### 5.2 随从和社区终端

使用以下接口需要 StarEngine 和 Astral Dice 均达到 `2.0.0-pre.2`。库已更新而主模组可能较旧时，先查询 `AstralDiceApi.supportsCompanionsAndResearch()`。在服务端线程执行游戏操作。

- 调用 `PartyApi.registerCompanion(type, owner, true)` 让随从继承主人的临时交战关系。省略第三个参数时保留原行为。随从不占用队伍名额。
- `AstralDiceApi.entityActions()` 查询目标规则、预检并执行立牌技能、效果牌和战斗牌装配。将真实库存中的物品栈交给服务，成功后由主模组扣除。延迟发射与实际命中是两个阶段。
- `companionResources()` 管理独立层数、主人授权的 Token 预算和星光兑换。`globalEvents()` 登记已加载的随从、请求事件和选择候选。
- `research()` 暴露内置研究、材料、进度、有效许可和终端会话。调用 `registerResearchProject` 时一并提交项目、任务依赖和奖励。须在主模组冻结内容前注册，项目和任务 ID 是存档键。附属项目在未安装闪存的终端中显示。

## 6. 版本与兼容

- 开发线 `next` 使用 `<年份>.<季度>-SNAPSHOT.<序号>`。三个平台的 `lib_version` 一致，`mod_version` 另带加载器和游戏版本后缀。
- 正式版遵循语义化版本规则，公开 API 发生不兼容变更时需要升级主版本号。
- 使用第 4.2 节的坐标与加载器范围。源码在三套工具链中分别编译，升级前请检查[更新日志](CHANGELOG_ZH.md)中的 API 变更。

---

## 7. 许可

源码 **GPL-3.0-only**（仅第 3 版，不是 “any later version”），见 [LICENSE](LICENSE)（GPL 正文之后是〈Project licensing notes〉说明块）。

`1.0.0` 到 `1.0.12` 的全部发布，以及已分发的 `1.1.0-pre.1` / `1.1.0-pre.2` 构建，**仍为 MIT**，该授权不可撤回，MIT 原文见对应发布 tag 的 `LICENSE`；工作树内不再单独保留 MIT 文件。
