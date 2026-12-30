package com.merlinkitsune.starengine.api.astral;

import com.merlinkitsune.starengine.api.astral.anvil.AnvilUpgradeHandler;
import com.merlinkitsune.starengine.api.astral.card.AddonCombatCardSpec;
import com.merlinkitsune.starengine.api.astral.card.AddonEffectCardSpec;
import com.merlinkitsune.starengine.api.astral.chip.AddonChipSpec;
import com.merlinkitsune.starengine.api.astral.chip.ChipEquipScope;
import com.merlinkitsune.starengine.api.astral.choice.CardChoiceType;
import com.merlinkitsune.starengine.api.astral.combat.AttackPowerModifier;
import com.merlinkitsune.starengine.api.astral.combat.CombatResolutionListener;
import com.merlinkitsune.starengine.api.astral.combat.CombatStat;
import com.merlinkitsune.starengine.api.astral.combat.CombatStatHandle;
import com.merlinkitsune.starengine.api.astral.combat.CombatStatHook;
import com.merlinkitsune.starengine.api.astral.combat.CombatStatStage;
import com.merlinkitsune.starengine.api.astral.combat.DamageCategory;
import com.merlinkitsune.starengine.api.astral.combat.DefensePowerModifier;
import com.merlinkitsune.starengine.api.astral.combat.DiceCombatFactor;
import com.merlinkitsune.starengine.api.astral.combat.ExtraDamageModifier;
import com.merlinkitsune.starengine.api.astral.combat.OwnerCombatSnapshot;
import com.merlinkitsune.starengine.api.astral.combat.SpellDamageMatcher;
import com.merlinkitsune.starengine.api.astral.combat.SpellDamageModifier;
import com.merlinkitsune.starengine.api.astral.combat.VictimDamageModifier;
import com.merlinkitsune.starengine.api.astral.data.DiceLoadout;
import com.merlinkitsune.starengine.api.astral.data.DiceTierView;
import com.merlinkitsune.starengine.api.astral.data.SignProgressView;
import com.merlinkitsune.starengine.api.astral.event.AstralEvent;
import com.merlinkitsune.starengine.api.astral.event.AstralEventTrigger;
import com.merlinkitsune.starengine.api.astral.guide.MimiGuideApi;
import com.merlinkitsune.starengine.api.astral.playerlike.PlayerLikeCapability;
import com.merlinkitsune.starengine.api.astral.playerlike.PlayerLikeHandler;
import com.merlinkitsune.starengine.api.astral.playerlike.PlayerLikeWallet;
import com.merlinkitsune.starengine.api.astral.research.ResearchProjects;
import com.merlinkitsune.starengine.api.astral.shop.AddonCardShopSpec;
import com.merlinkitsune.starengine.api.astral.shop.ChipShopRollSettings;
import com.merlinkitsune.starengine.api.astral.sign.AddonSignSpec;
import com.merlinkitsune.starengine.api.combat.HostileTargets;
import com.merlinkitsune.starengine.api.combat.damage.DamageHook;
import com.merlinkitsune.starengine.api.combat.damage.DamageHooks;
import com.merlinkitsune.starengine.api.combat.damage.DamagePhase;
import com.merlinkitsune.starengine.api.combat.damage.HookHandle;
import com.merlinkitsune.starengine.api.content.chip.ChipCategory;
import com.merlinkitsune.starengine.api.content.chip.ChipDescriptor;
import com.merlinkitsune.starengine.api.content.chip.ChipSchool;
import com.merlinkitsune.starengine.api.content.sign.SignDescriptor;
import com.merlinkitsune.starengine.api.economy.EntityWallet;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.target.TargetType;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Astral Dice 对外门面。主模组初始化时通过 {@link #install(AstralDiceService, Function)}
 * 一次安装服务与立牌进度读取器。附属应在主模组初始化后调用服务。
 **/
public final class AstralDiceApi {

    /** Shared server authority for companion mods. No Astral Dice implementation types are needed. */
    public static java.util.Optional<com.merlinkitsune.starengine.api.party.PartyApi> parties(
            net.minecraft.server.MinecraftServer server) {
        return com.merlinkitsune.starengine.api.party.PartyApi.find(server);
    }


    private record Registration(AstralDiceService service, Function<ItemStack, SignProgressView> signs) {
    }

    private static volatile Registration registration;

    private AstralDiceApi() {
    }

    /** 安装服务及立牌进度读取实现，由主模组的平台入口调用。 */
    public static void install(AstralDiceService impl, Function<ItemStack, SignProgressView> signProgress) {
        registration = new Registration(Objects.requireNonNull(impl, "impl"),
                Objects.requireNonNull(signProgress, "signProgress"));
    }

    /** 是否有 Astral Dice 消费方提供服务。 */
    public static boolean isInstalled() {
        return registration != null;
    }

    /** 当前实现；未安装即失败，避免静默空实现。 */
    public static AstralDiceService service() {
        return requireRegistration().service();
    }

    /** Safe to call before installation or with an older host. Requires StarEngine 2.0.0-pre.2. */
    public static boolean supportsCompanionsAndResearch() {
        Registration current = registration;
        return current != null && current.service().supportsCompanionsAndResearch();
    }

    /**
     * Register the same project on both sides during common setup, after host installation
     * and item registration, before the first server start freezes the catalog.
     * Do not register from per-player callbacks. Duplicate IDs and late registration are rejected.
     */
    public static void registerResearchProject(ResearchProjects.Project project) {
        service().registerResearchProject(project);
    }

    /** @since 2.0.0-pre.3 */
    public static boolean supportsEquipmentSources() {
        var current = registration;
        return current != null && current.service().supportsEquipmentSources();
    }


    /**
     * Read the displayed defense before rolls, without triggering combat. Query on the level
     * thread. A client reads synchronized attributes and effects, an older host returns empty.
     * @since 2.0.0-pre.6
     */
    public static java.util.OptionalInt defensePowerBeforeRolls(LivingEntity target) {
        return service().defensePowerBeforeRolls(target);
    }
    /** Merged companion equipment. Requires a host supporting external sources. */
    public static EquipmentAccess equipment() { return service().equipment(); }

    /** Built-in terminal operations and addon projects. Use research().projects() for the latter. */
    public static ResearchAccess research() { return service().research(); }
    public static EntityActions entityActions() { return service().entityActions(); }
    public static CompanionResources companionResources() { return service().companionResources(); }
    public static GlobalEventAccess globalEvents() { return service().globalEvents(); }

    /** Pack controls for existing content, installed by the host. */
    public static PackAccess pack() {
        return service().pack();
    }

    private static Registration requireRegistration() {
        Registration current = registration;
        if (current == null) {
            throw new IllegalStateException(
                    "AstralDiceService 未安装：请确认 astral_dice 已加载，且没有在模组初始化前调用 AstralDiceApi。");
        }
        return current;
    }

    /**
    * 注册一个骰子阶层并绑定实际物品，返回只读视图：这是附属新增可玩骰子的推荐入口。
    *
    * <p>写入主模组骰子注册表（筹码栏 / 卡牌栏 / 星愿铁砧识别）。
    * {@code chipSlots} 返回该星级下的**绝对筹码格数**，不是每级增量。
    */
    public static DiceTierView registerDiceTierView(
            String id, Supplier<Item> item, int cardSlots, IntUnaryOperator chipSlots) {
        return service().registerDiceTierView(id, item, cardSlots, chipSlots);
    }

    /** 按 id 取可玩骰子的只读视图;未注册返回 {@code null}。 */
    public static DiceTierView diceTierView(String id) {
        return service().diceTierView(id);
    }

    /** 全部已注册可玩骰子的只读视图(快照,不受后续注册影响)。 */
    public static List<DiceTierView> diceTierViews() {
        return service().diceTierViews();
    }

    /** 注册一个立牌描述符。库侧只接受已构造好的描述符,故这里代为构造。 */
    public static SignDescriptor registerSign(String id, String school, int activeCooldownTicks) {
        return service().registerSign(id, school, activeCooldownTicks);
    }

    /** 按 id 取立牌描述符;不存在返回 {@code null}。 */
    public static SignDescriptor sign(String id) {
        return service().sign(id);
    }

    /** 注册一个筹码描述符。库侧只接受已构造好的描述符,故这里代为构造。 */
    public static ChipDescriptor registerChip(String id, ChipSchool school, ChipCategory category,
                                              int price, int weight) {
        return service().registerChip(id, school, category, price, weight);
    }

    /** 按 id 取筹码描述符;不存在返回 {@code null}。 */
    public static ChipDescriptor chip(String id) {
        return service().chip(id);
    }

    /** Returns the effective Chip Shop settings as an immutable snapshot. */
    public static ChipShopRollSettings chipShopRollSettings() {
        return service().chipShopRollSettings();
    }

    /**
     * Replaces the Chip Shop settings for subsequent rolls in this server process.
     * Already saved offers keep their original draw. Pass {@link ChipShopRollSettings#DEFAULT}
     * to restore the default settings.
     */
    public static void setChipShopRollSettings(ChipShopRollSettings settings) {
        service().setChipShopRollSettings(Objects.requireNonNull(settings, "settings"));
    }

    /** 注册一个实体钱包:匹配谓词命中时由库侧钱包表解析到该钱包。 */
    public static void registerWallet(String id, Predicate<LivingEntity> matches, EntityWallet wallet) {
        service().registerWallet(id, matches, wallet);
    }

    /** 注册一个伤害钩子,返回的句柄可用于注销。 */
    public static HookHandle registerDamageHook(DamagePhase phase, int priority, DamageHook hook) {
        return service().registerDamageHook(phase, priority, hook);
    }

    /** 全部已注册立牌（库侧快照）。 */
    public static List<SignDescriptor> signs() {
        return service().signs();
    }

    /** 全部已注册筹码（库侧快照）。 */
    public static List<ChipDescriptor> chips() {
        return service().chips();
    }

    /** 全部立牌 id。 */
    public static List<String> signIds() {
        return service().signIds();
    }

    /** 全部筹码 id。 */
    public static List<String> chipIds() {
        return service().chipIds();
    }

    /** 全部可玩骰面阶级 id（与 {@link #diceTierViews()} 同源）。 */
    public static List<String> diceTierIds() {
        return service().diceTierIds();
    }

    /** 内容注册表是否已冻结。 */
    public static boolean isContentFrozen() {
        return service().isContentFrozen();
    }

    /** 该实体当前是否存在可用钱包。 */
    public static boolean walletAvailable(LivingEntity entity) {
        return service().walletAvailable(entity);
    }

    /** 该实体钱包余额；没有钱包时返回 0。 */
    public static long walletBalance(LivingEntity entity) {
        return service().walletBalance(entity);
    }

    /** 该实体钱包余额是否不少于 {@code amount}（{@code amount < 0} 返回 false）。 */
    public static boolean walletHasBalance(LivingEntity entity, long amount) {
        return service().walletHasBalance(entity, amount);
    }

    /** 向该实体钱包存入（服务端）；金额必须为正，失败返回 false。 */
    public static boolean walletDeposit(LivingEntity entity, long amount) {
        return service().walletDeposit(entity, amount);
    }

    /** 从该实体钱包取出（服务端）；金额必须为正，失败返回 false。 */
    public static boolean walletWithdraw(LivingEntity entity, long amount) {
        return service().walletWithdraw(entity, amount);
    }

    /**
    * 钱包转账：先取出、再存入，存入失败时尽力退回。
    *
    * <p>库侧没有原子转账原语，因此这是**尽力而为**的两步操作；退回也失败时只记录日志并返回 false。
    */
    public static boolean walletTransfer(LivingEntity from, LivingEntity to, long amount) {
        return service().walletTransfer(from, to, amount);
    }

    /** 按来源查询基础伤害类型。实际命中可能根据攻防双方转为骰战近战。 */
    public static DamageCategory damageCategory(DamageSource source) {
        return service().damageCategory(source);
    }

    /** Uses the current hit when available, including the effective dice melee decision. */
    public static DamageCategory damageCategory(DamageSource source, LivingEntity target) {
        return service().damageCategory(source, target);
    }

    /**
    * 注册只对某个大类生效的伤害钩子。
    *
    * <p>底层仍使用 StarEngine 的 {@link DamageHooks}：类别不匹配时返回 {@link EventResult#PASS}，
    * 按实际命中分类，不打断同阶段其它钩子。
    */
    public static HookHandle registerDamageHook(DamageCategory category, DamagePhase phase, int priority,
                                                DamageHook hook) {
        return service().registerDamageHook(category, phase, priority, hook);
    }

    /** 注册骰战属性钩子。 */
    public static CombatStatHandle registerCombatStatHook(CombatStat stat, CombatStatStage stage, int priority,
                                                         CombatStatHook hook) {
        return service().registerCombatStatHook(stat, stage, priority, hook);
    }

    /**
    * 注册一个类玩家生物处理器（`id` 形如 `namespace:path`）。
    *
    * <p>注册后选牌 / 发牌 / 立牌受赠等走 {@code PlayerLikeTargets} 的主流程都会把它当玩家对待。
    * 玩家本身恒为类玩家，不需要注册。
    */
    public static void registerPlayerLike(String id, PlayerLikeHandler handler) {
        service().registerPlayerLike(id, handler);
    }

    /** 按 namespace / path 两段注册（26.1.2 线标识符类型已分家，故门面只收两段字符串）。 */
    public static void registerPlayerLike(String namespace, String path, PlayerLikeHandler handler) {
        service().registerPlayerLike(namespace, path, handler);
    }

    /** 该实体是否被当作类玩家（玩家恒为 {@code true}）。 */
    public static boolean isPlayerLike(LivingEntity entity) {
        return service().isPlayerLike(entity);
    }

    /** 选择器能否选中该目标（与游戏内选牌口径一致）。 */
    public static boolean matchesPlayerSelection(TargetType type, Player selector, LivingEntity target) {
        if (type == TargetType.PLAYER_OR_REGISTERED) {
            return com.merlinkitsune.starengine.target.SelectorTargets.matches(type, selector, target);
        }
        return service().matchesPlayerSelection(type, selector, target);
    }

    /**
    * 能力位查询。
    *
    * <p>{@code SIGNS} / {@code CHIPS} 走内部注册表；{@code WALLET} 看门面钱包表是否已注册且可用；
    * 玩家三项恒真。
    */
    public static boolean supportsPlayerLikeCapability(LivingEntity entity, PlayerLikeCapability capability) {
        return service().supportsPlayerLikeCapability(entity, capability);
    }

    /**
    * 把卡牌发给类玩家目标（玩家走原版发牌路径）。
    *
    * <p>{@code giver} 允许 {@code null}：类玩家实体（女仆 / 召唤物等）本身无法充当
    * {@link ServerPlayer}，它们发牌时按「发牌者未知」处理 —— 卡牌照常交付，只是不结算
    * 依赖发牌者身份的被动（蛟龙「湖沼之王」等）。这与
    * {@code VitaminPillChipItem#giveCard(Player, Player, ItemStack)} 对 {@code null}
    * 的既有约定一致，也是附属「女仆发牌给玩家」这条路的前提。
    */
    public static boolean giveCardTo(ServerPlayer giver, LivingEntity receiver, ItemStack card) {
        return service().giveCardTo(giver, receiver, card);
    }

    /**
    * 给目标发一件物品（服务端）：玩家走中央漏斗（星币入钱包 → 进包 → 掉地），
    * 类玩家生物走其注册 handler。
    *
    * <p>两类接收方同口径：{@code true} = 已交付；{@code false} 只表示接收方不是类玩家目标
    * （或调用发生在客户端），此时调用方自行处理（掉落 / 提示）。玩家分支恒 {@code true}，
    * 背包满会在漏斗内就地掉地，不会静默丢失。
    */
    public static boolean giveItemTo(LivingEntity receiver, ItemStack stack) {
        return service().giveItemTo(receiver, stack);
    }

    /** 是否是可装备的骰子物品。 */
    public static boolean isDiceItem(ItemStack stack) {
        return service().isDiceItem(stack);
    }

    /** 是否是卡牌（战斗牌 {@code CardItem} 或效果牌 {@code BaseEffectCardItem}）。 */
    public static boolean isCardItem(ItemStack stack) {
        return service().isCardItem(stack);
    }

    /** 骰子星级；非骰子返回 0。 */
    public static int diceStarLevel(ItemStack stack) {
        return service().diceStarLevel(stack);
    }

    /** 骰子提供的卡牌格数；非骰子返回 0。 */
    public static int diceCardSlots(ItemStack stack) {
        return service().diceCardSlots(stack);
    }

    /** 骰子提供的筹码格数（不含立牌加成）；非骰子或未登记骰子返回 0。 */
    public static int diceChipSlots(ItemStack stack) {
        return service().diceChipSlots(stack);
    }

    /**
    * 该物品是否是**已登记骰阶**的骰子。
    *
    * <p>与 {@link #isDiceItem(ItemStack)} 的差别只在语义：本方法走骰阶注册表
    * （{@code DiceTierRegistry}），附属注册的骰子同样为 {@code true}。
    * 凡是「按骰子展示 tooltip / 判定骰子专属逻辑」的地方都应该用它，
    * 不要再硬编码自家骰子物品清单。
    */
    public static boolean hasDiceTier(ItemStack stack) {
        return service().hasDiceTier(stack);
    }

    /**
    * 读取一件骰子的卡牌栏快照（只读）。
    *
    * <p>装配会销毁卡牌物品栈，卡牌栏真值只在骰子的 {@code WeaponEnhancement} 组件里；
    * 想要物品请调用 {@link #unequipAllCards(ItemStack, LivingEntity)}。
    * 非骰子 / 空栈返回 {@link DiceLoadout#EMPTY}。
    */
    public static DiceLoadout diceLoadout(ItemStack dice) {
        return service().diceLoadout(dice);
    }

    /**
    * 把一张卡牌装进骰子的卡牌栏（服务端；语义与卡牌界面逐行等价）。
    *
    * <p>成功时**不**扣卡牌栈 —— 门面只改骰子数据，由调用方自行扣减
    * （界面里就是「装了就没了」）。失败原因包括：不是骰子、不是战斗牌、
    * 该侧卡牌位已满、该侧费用超限。
    *
    * @param owner 费用折扣判定对象（护法立牌「名刀」等）；{@code null} = 无主宿主，
    *              按基础费用计算，且不推送教主立牌的装备钩子
    */
    public static boolean equipCard(ItemStack dice, ItemStack card, Player owner) {
        return service().equipCard(dice, card, owner);
    }

    /** 只判断装得下与否，不写入骰子。 */
    public static boolean canEquipCard(ItemStack dice, ItemStack card, Player owner) {
        return service().canEquipCard(dice, card, owner);
    }

    /**
    * 卸下骰子卡牌栏里的全部卡牌并还原成物品栈交还宿主（服务端）。
    *
    * <p>玩家走原版归还逻辑（进包，满包掉地）；其他类玩家宿主走 {@link #giveItemTo}，
    * 再退化为原地掉落。非玩家宿主重建的临时牌无法补回临时标记（标记 API 需要
    * {@link Player}），会还原成普通卡牌。
    *
    * @return 实际归还张数
    */
    public static int unequipAllCards(ItemStack dice, LivingEntity holder) {
        return service().unequipAllCards(dice, holder);
    }

    /**
    * 让任意实体使用一张卡牌（服务端；玩家与原版 {@code ItemStack#use} 同一管线）。
    *
    * <p>非玩家仅对已登记且受支持的实际持牌者执行。显式目标、方块面、
    * 失败原因和延迟结算请使用 {@link #entityActions()}。提交成功后不得重复扣牌。
    */
    public static boolean useCardOn(LivingEntity user, ItemStack card) {
        return service().useCardOn(user, card);
    }

    /**
    * 为玩家打开卡牌栏（服务端）；未佩戴骰子时推送 actionbar 提示并返回 false。
    *
    * <p>客户端调用会抛 {@link IllegalStateException}；界面 id / 骰子槽解析由平台层决定。
    */
    public static boolean openCardInventory(ServerPlayer player) {
        return service().openCardInventory(player);
    }

    /** 实体装备变化后刷新筹码格数（类玩家宿主必须由附属在换装时调用）。 */
    public static void refreshDiceChipSlots(LivingEntity holder) {
        service().refreshDiceChipSlots(holder);
    }

    /** 是否是立牌物品。 */
    public static boolean isSignItem(ItemStack stack) {
        return service().isSignItem(stack);
    }

    /** Read a sign stack's level and next upgrade. Returns null for unsupported items or platforms. */
    public static SignProgressView signProgress(ItemStack stack) {
        return requireRegistration().signs().apply(stack);
    }

    /**
    * 激活一件立牌（非玩家宿主的主动技能入口）。
    *
    * <p>玩家宿主请直接走立牌自身的玩家流程；本方法对玩家恒返回 {@code false}（与三条线语义一致）。
    * 三线均复核当前装备。显式目标请使用 {@link #entityActions()}，
    * 大侦探的全体事件候选和确认请使用 {@link #globalEvents()}。
    */
    public static boolean activateSign(ItemStack stack, LivingEntity holder) {
        return service().activateSign(stack, holder);
    }

    /** 实体身上是否有"骰子祝福"（三线效果注册器类型不同，经平台层判定）。 */
    public static boolean hasDiceBlessing(LivingEntity entity) {
        return service().hasDiceBlessing(entity);
    }

    /** 注册额外攻击方（骰战参与者）。`owner` 只用于日志溯源。 */
    public static void registerDiceCombatParticipant(String owner, Predicate<LivingEntity> predicate) {
        service().registerDiceCombatParticipant(owner, predicate);
    }

    /** 该实体是否已被登记为骰战参与者。 */
    public static boolean isDiceCombatParticipant(LivingEntity entity) {
        return service().isDiceCombatParticipant(entity);
    }

    /** 清空参与者登记（仅测试用）。 */
    public static void clearDiceCombatParticipantsForTests() {
        service().clearDiceCombatParticipantsForTests();
    }

    /**
    * 注册类玩家生物的钱包（同一 `id` 重复注册时后者覆盖）。
    *
    * <p>玩家不需要注册：玩家账户走 {@link #walletBalance} 一族。本表只影响非玩家宿主，
    * 游戏内的钱包解析在内部绑定未命中后会回落到这里（neo-1.21.1 / forge-1.20.1 / neo-26.1.2）。
    */
    public static void registerPlayerLikeWallet(String id, Predicate<LivingEntity> matches, PlayerLikeWallet wallet) {
        service().registerPlayerLikeWallet(id, matches, wallet);
    }

    /** 解析类玩家生物的钱包；没有注册返回 {@code null}（玩家请用 {@link #walletBalance}）。 */
    public static PlayerLikeWallet playerLikeWallet(LivingEntity holder) {
        return service().playerLikeWallet(holder);
    }

    /** 类玩家钱包是否可用。 */
    public static boolean isPlayerLikeWalletAvailable(LivingEntity holder) {
        return service().isPlayerLikeWalletAvailable(holder);
    }

    /** 类玩家生物余额；无钱包返回 0。 */
    public static long playerLikeWalletBalance(LivingEntity holder) {
        return service().playerLikeWalletBalance(holder);
    }

    /** 类玩家生物扣款；余额不足 / 无钱包返回 {@code false} 且无副作用。 */
    public static boolean playerLikeWalletWithdraw(LivingEntity holder, int amount) {
        return service().playerLikeWalletWithdraw(holder, amount);
    }

    /** 类玩家生物退款；默认钱包不支持时返回 {@code false}。 */
    public static boolean playerLikeWalletDeposit(LivingEntity holder, int amount) {
        return service().playerLikeWalletDeposit(holder, amount);
    }

    /**
    * 注册"额外敌对目标"探针（可多次注册，按注册顺序短路）。
    *
    * <p>直接调库的 {@code HostileTargets.installExtraHostileProbe} 是后装覆盖；本门面只装一次复合探针，
    * 之后所有注册都在复合探针内部聚合，互不顶掉。
    *
    * @return 复合探针是否已装到库上
    */
    public static boolean registerHostileProbe(Predicate<Entity> probe) {
        return service().registerHostileProbe(probe);
    }

    /** 该目标是否敌对（含门面注册的额外探针）。 */
    public static boolean isHostileTarget(Entity target) {
        return service().isHostileTarget(target);
    }

    /** 该目标是否对指定观察者敌对（含"曾主动攻击观察者的玩家"口径）。 */
    public static boolean isHostileTarget(Entity viewer, Entity target) {
        return service().isHostileTarget(viewer, target);
    }

    /**
    * 注册骰战攻击力修饰器：按注册顺序依次作用于攻击力。
    *
    * <p>请只在初始化阶段调用（内容冻结 / 战斗开始之前）。内部注册表不是线程安全的，
    * 运行期注册可能被并发遍历而漏算。
    */
    public static void registerAttackModifier(AttackPowerModifier modifier) {
        service().registerAttackModifier(modifier);
    }

    /**
    * 注册骰战防御力修饰器：按注册顺序依次作用于防御力。
    *
    * <p>请只在初始化阶段调用（内容冻结 / 战斗开始之前）。内部注册表不是线程安全的，
    * 运行期注册可能被并发遍历而漏算。
    */
    public static void registerDefenseModifier(DefensePowerModifier modifier) {
        service().registerDefenseModifier(modifier);
    }

    /**
    * 注册命中后的额外加伤修饰器：点数按独立伤害类型单独结算，不并入攻击力。
    *
    * <p>请只在初始化阶段调用（内容冻结 / 战斗开始之前）。内部注册表不是线程安全的，
    * 运行期注册可能被并发遍历而漏算。
    */
    public static void registerExtraDamageModifier(ExtraDamageModifier modifier) {
        service().registerExtraDamageModifier(modifier);
    }

    /**
    * 注册受击侧伤害倍率修饰器：按受伤方 + 伤害来源实时判定，作用于任何来源的伤害。
    *
    * <p>请只在初始化阶段调用（内容冻结 / 战斗开始之前）。内部注册表不是线程安全的，
    * 运行期注册可能被并发遍历而漏算。
    */
    public static void registerVictimDamageModifier(VictimDamageModifier modifier) {
        service().registerVictimDamageModifier(modifier);
    }

    /**
    * 注册骰战最终伤害因子：按注册顺序依次乘算最终伤害。
    *
    * <p>请只在初始化阶段调用（内容冻结 / 战斗开始之前）。内部注册表不是线程安全的，
    * 运行期注册可能被并发遍历而漏算。
    */
    public static void registerDiceCombatFactor(DiceCombatFactor modifier) {
        service().registerDiceCombatFactor(modifier);
    }

    /**
    * 注册外部魔法判定。命中时归入 {@link DamageCategory#EXTERNAL_MAGIC}。
    */
    public static void registerSpellDamageMatcher(SpellDamageMatcher modifier) {
        service().registerSpellDamageMatcher(modifier);
    }

    /**
    * 注册法伤加成修饰器：isActive → apply（累积加算）→ onHit 三钩子。
    *
    * <p>请只在初始化阶段调用（内容冻结 / 战斗开始之前）。内部注册表不是线程安全的，
    * 运行期注册可能被并发遍历而漏算。
    */
    public static void registerSpellDamageModifier(SpellDamageModifier modifier) {
        service().registerSpellDamageModifier(modifier);
    }

    /** 让玩家进入「选目标」状态；已有会话或参数非法返回 false。 */
    public static boolean startTargetSelection(ServerPlayer player, String actionId) {
        return service().startTargetSelection(player, actionId);
    }

    /** 该玩家是否正在选目标。 */
    public static boolean isSelectingTarget(Player player) {
        return service().isSelectingTarget(player);
    }

    /** 当前选目标会话的 token（喂给 {@link #confirmTargetSelection}）；没有会话返回 -1。 */
    public static int targetSelectionToken(Player player) {
        return service().targetSelectionToken(player);
    }

    /**
    * 把玩家选中的实体回传给会话。
    *
    * <p>服务端会自己校验 token / 目标可见性 / 距离；不匹配的调用什么都不改。
    */
    public static void confirmTargetSelection(ServerPlayer player, int token, int targetId) {
        service().confirmTargetSelection(player, token, targetId);
    }

    /** 取消选目标会话（按 token）。 */
    public static void cancelTargetSelection(ServerPlayer player, int token) {
        service().cancelTargetSelection(player, token);
    }

    /** 打开「选卡」界面（槽位数 = 必须放满数）；返回会话 token，&lt;0 表示被拒。 */
    public static int startCardChoice(ServerPlayer player, int slotCount, CardChoiceType type,
                                      Consumer<List<ItemStack>> callback) {
        return service().startCardChoice(player, slotCount, type, callback);
    }

    /** 打开「变长下限」选卡界面：{@code slotCount} 个槽、确认时至少放 {@code minSlots} 张。 */
    public static int startCardChoice(ServerPlayer player, int slotCount, int minSlots, CardChoiceType type,
                                      Consumer<List<ItemStack>> callback) {
        return service().startCardChoice(player, slotCount, minSlots, type, callback);
    }

    /** 注册一条星界事件（内容冻结前调用；id 重复时以库侧校验结果为准）。 */
    public static void registerAstralEvent(AstralEvent event) {
        service().registerAstralEvent(event);
    }

    /** 按 id 查一条已登记的星界事件；未登记返回 {@code null}。 */
    public static AstralEvent astralEvent(String eventId) {
        return service().astralEvent(eventId);
    }

    /** 按 id 触发一条星界事件（不带归因方）。 */
    public static boolean triggerAstralEvent(Player triggerer, String eventId, AstralEventTrigger source) {
        return service().triggerAstralEvent(triggerer, eventId, source);
    }

    /** 按 id 触发一条星界事件；{@code tierOwner} 可空。触发器不在事件允许集合内时返回 false。 */
    public static boolean triggerAstralEvent(Player triggerer, Player tierOwner, String eventId,
                                             AstralEventTrigger source) {
        return service().triggerAstralEvent(triggerer, tierOwner, eventId, source);
    }

    /** 注册骰战结算完成回调（玩家路径与注册生物近战路径各发一次）。 */
    public static void registerCombatResolutionListener(CombatResolutionListener listener) {
        service().registerCombatResolutionListener(listener);
    }

    /** 读本模组效果的层数（amplifier + 1）；没有该效果返回 0。 */
    public static int effectLevel(LivingEntity entity, String effectId) {
        return service().effectLevel(entity, effectId);
    }

    /** 读本模组效果的剩余时长（tick）；没有该效果返回 0。 */
    public static int effectRemainingTicks(LivingEntity entity, String effectId) {
        return service().effectRemainingTicks(entity, effectId);
    }

    /** 施加本模组效果；id 不识别或 {@code durationTicks <= 0} 时返回 false。 */
    public static boolean applyAstralEffect(LivingEntity entity, String effectId, int durationTicks, int amplifier) {
        return service().applyAstralEffect(entity, effectId, durationTicks, amplifier);
    }

    /** 当前登记的全部本模组效果 id（完整字符串）。 */
    public static Set<String> astralEffectIds() {
        return service().astralEffectIds();
    }

    /** 是否为可存入钱包的货币物品（星币 / 星币袋）。 */
    public static boolean isStarCoin(ItemStack stack) {
        return service().isStarCoin(stack);
    }

    /**
    * 物品的星币面额：1 星币 = 1、1 星币袋 = 9，其它（含空栈）返回 0。
    *
    * <p>面额语义由各加载器线实现；若某线未接线会返回 0，与「不是货币」不可区分。
    */
    public static long starCoinValue(ItemStack stack) {
        return service().starCoinValue(stack);
    }

    /**
    * 玩家物品栏（36 格）与副手携带的星币面额合计，星币袋按 9 折算；**不是物品件数**。
    *
    * <p>只读物品，不动钱包，也不移除任何物品。
    */
    public static long countCarriedStarCoins(Player player) {
        return service().countCarriedStarCoins(player);
    }

    /**
    * 把玩家物品栏与副手的全部星币/星币袋折算进钱包并移除物品；返回实际入账面额。
    *
    * <p>仅服务端有效，0 表示没有货币或钱包不可用。顺序是先入账、后清物，不会出现「东西没了钱也没到」。
    */
    public static long depositCarriedStarCoins(Player player) {
        return service().depositCarriedStarCoins(player);
    }

    /**
    * 用本模组的中央发放漏斗给玩家发一件物品。
    *
    * <p>星币/星币袋在钱包开关与「获得即入钱包」同时开启时直接入钱包，否则进物品栏，物品栏满则掉地。
    * 返回是否已交给漏斗处理；客户端 / 空栈返回 false。
    */
    public static boolean giveItemToPlayer(Player player, ItemStack stack) {
        return service().giveItemToPlayer(player, stack);
    }

    /** 星币钱包功能是否启用。 */
    public static boolean walletFeatureEnabled() {
        return service().walletFeatureEnabled();
    }

    /** 「获得星币时直接存入钱包」是否生效（钱包关闭时恒 false）。 */
    public static boolean autoDepositOnObtain() {
        return service().autoDepositOnObtain();
    }

    /** actionbar 消息显示总时长（tick）。 */
    public static int actionBarDurationTicks() {
        return service().actionBarDurationTicks();
    }

    /** actionbar 消息淡出时长（tick）。 */
    public static int actionBarFadeTicks() {
        return service().actionBarFadeTicks();
    }

    /**
    * 冻结内容注册表(骰面阶级 / 立牌 / 筹码),冻结后再注册会被库侧拒绝。
    *
    * <p>由主模组在服务器启动后调用;可重复调用。附属模组应在此之前完成注册,
    * 不要自行提前冻结。
    */
    public static void freezeContent() {
        service().freezeContent();
    }
    /** 选卡界面类型判定（语义见 {@link com.merlinkitsune.starengine.api.astral.choice.CardChoiceType#matches}). */
    public static boolean matchesCardChoice(com.merlinkitsune.starengine.api.astral.choice.CardChoiceType type, ItemStack stack) {
        return service().matchesCardChoice(type, stack);
    }

    /** Registration API for addon chapters and entries in Mimi's Design Guide. */
    public static MimiGuideApi guide() {
        return service().guide();
    }

    /** Registers a full addon chip specification (including equip scope, predicate and shop icon). */
    public static void registerAddonChip(AddonChipSpec spec) {
        service().registerAddonChip(Objects.requireNonNull(spec, "spec"));
    }

    /** Immutable snapshot of registered addon chip specifications. */
    public static List<AddonChipSpec> addonChips() {
        return service().addonChips();
    }

    /** Equip scope for a chip stack; defaults to {@link ChipEquipScope#BOTH} for built-in/unregistered stacks. */
    public static ChipEquipScope chipEquipScope(ItemStack stack) {
        return service().chipEquipScope(stack);
    }

    /** Whether {@code holder} may equip {@code stack} according to registered scope and predicate rules. */
    public static boolean canEquipChip(LivingEntity holder, ItemStack stack) {
        return service().canEquipChip(holder, stack);
    }

    /** Registers an addon card offer for the Card Shop. */
    public static void registerCardShopOffer(AddonCardShopSpec spec) {
        service().registerCardShopOffer(Objects.requireNonNull(spec, "spec"));
    }

    /** Immutable snapshot of registered addon Card Shop offers. */
    public static List<AddonCardShopSpec> addonCardShopOffers() {
        return service().addonCardShopOffers();
    }

    /**
     * Registers a dice tier with an explicit tier level ({@code 0..4}, e.g. diamond=2, netherite=3;
     * {@code -1} unspecified). Keeps the 4-argument overload untouched for backwards compatibility.
     */
    public static DiceTierView registerDiceTierView(
            String id, Supplier<Item> item, int cardSlots, IntUnaryOperator chipSlots, int tierLevel) {
        return service().registerDiceTierView(id, item, cardSlots, chipSlots, tierLevel);
    }

    /** Returns the registered dice tier level ({@code 0..4}), or {@code -1} if unspecified/unsupported. */
    public static int diceTierLevel(ItemStack stack) {
        return service().diceTierLevel(stack);
    }

    /** Registers an addon combat card specification. */
    public static void registerCombatCard(AddonCombatCardSpec spec) {
        service().registerCombatCard(Objects.requireNonNull(spec, "spec"));
    }

    /** Registers an addon effect card specification. */
    public static void registerEffectCard(AddonEffectCardSpec spec) {
        service().registerEffectCard(Objects.requireNonNull(spec, "spec"));
    }

    /** Immutable snapshot of registered addon combat card specifications. */
    public static List<AddonCombatCardSpec> addonCombatCards() {
        return service().addonCombatCards();
    }

    /** Immutable snapshot of registered addon effect card specifications. */
    public static List<AddonEffectCardSpec> addonEffectCards() {
        return service().addonEffectCards();
    }

    /** Registers an addon sign specification. */
    public static void registerAddonSign(AddonSignSpec spec) {
        service().registerAddonSign(Objects.requireNonNull(spec, "spec"));
    }

    /** Immutable snapshot of registered addon sign specifications. */
    public static List<AddonSignSpec> addonSigns() {
        return service().addonSigns();
    }

    /** Returns {@code true} if {@code stack} corresponds to a registered addon sign. */
    public static boolean isAddonSign(ItemStack stack) {
        return service().isAddonSign(stack);
    }

    /** Registers a custom Astral Anvil upgrade handler under a stable string ID. */
    public static void registerAnvilUpgrade(String id, AnvilUpgradeHandler handler) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        service().registerAnvilUpgrade(id, Objects.requireNonNull(handler, "handler"));
    }

    /** Immutable snapshot of registered Astral Anvil upgrade handlers keyed by ID. */
    public static Map<String, AnvilUpgradeHandler> anvilUpgrades() {
        return service().anvilUpgrades();
    }

    /** Maps Astral rarity tier index (1=rare, 2=epic, 3=legendary, 4=pinnacle, 5=bizarre) to MC Rarity. */
    public static net.minecraft.world.item.Rarity astralRarity(int tier) {
        return service().astralRarity(tier);
    }

    /** Subscribes to committed active sign activations for both players and registered companions. */
    public static Runnable observeSignActivation(java.util.function.BiConsumer<LivingEntity, ItemStack> listener) {
        return service().observeSignActivation(Objects.requireNonNull(listener, "listener"));
    }

    /** Reduces the holder's active sign cooldown by a fraction of its max cooldown (clamped to now). */
    public static boolean reduceSignCooldownByMaxFraction(LivingEntity holder, double fraction) {
        if (holder == null || !Double.isFinite(fraction) || fraction <= 0.0D) {
            return false;
        }
        return service().reduceSignCooldownByMaxFraction(holder, Math.min(1.0D, fraction));
    }

    /** Subscribes to newly granted counter charges on any living entity. */
    public static Runnable observeCounterGranted(java.util.function.ObjIntConsumer<LivingEntity> listener) {
        return service().observeCounterGranted(Objects.requireNonNull(listener, "listener"));
    }

    /** Quietly grants counter charges without re-firing {@link #observeCounterGranted}. */
    public static boolean grantCounterCharges(LivingEntity target, int amount) {
        if (target == null || amount <= 0) {
            return false;
        }
        return service().grantCounterCharges(target, amount);
    }

    /** Captures an owner's non-base combat bonuses for single-direction mirroring. */
    public static OwnerCombatSnapshot combatBonusSnapshot(Player owner) {
        if (owner == null) {
            return OwnerCombatSnapshot.EMPTY;
        }
        OwnerCombatSnapshot snapshot = service().combatBonusSnapshot(owner);
        return snapshot == null ? OwnerCombatSnapshot.EMPTY : snapshot;
    }

    /** True while evaluating {@link #combatBonusSnapshot(Player)} on the current thread. */
    public static boolean isCombatSnapshotActive() {
        return service().isCombatSnapshotActive();
    }

    /** Sets or clears a transient flat attack power bonus modifier on {@code entity}. */
    public static void setTransientAttackBonus(LivingEntity entity, String key, int points) {
        if (entity == null || key == null || key.isBlank()) {
            return;
        }
        service().setTransientAttackBonus(entity, key, points);
    }

    /** Sets or clears a transient flat defense power bonus modifier on {@code entity}. */
    public static void setTransientDefenseBonus(LivingEntity entity, String key, int points) {
        if (entity == null || key == null || key.isBlank()) {
            return;
        }
        service().setTransientDefenseBonus(entity, key, points);
    }

    /** Forwards an addon dice item's Curios onEquip lifecycle into the host dice manager. */
    public static void onAddonDiceEquip(LivingEntity holder, ItemStack prevStack, ItemStack stack) {
        if (holder == null) {
            return;
        }
        service().onAddonDiceEquip(holder, prevStack, stack);
    }

    /** Forwards an addon dice item's Curios onUnequip lifecycle into the host dice manager. */
    public static void onAddonDiceUnequip(LivingEntity holder, ItemStack newStack, ItemStack stack) {
        if (holder == null) {
            return;
        }
        service().onAddonDiceUnequip(holder, newStack, stack);
    }

    /** Forwards an addon dice item's Curios tick lifecycle into the host dice manager. */
    public static void onAddonDiceTick(LivingEntity holder, ItemStack stack) {
        if (holder == null) {
            return;
        }
        service().onAddonDiceTick(holder, stack);
    }

    /** Attempts to shift-right-click auto-equip a dice stack into the player's dice Curios slot. */
    public static boolean tryAutoEquipDice(Player player, ItemStack stack) {
        if (player == null || stack == null || stack.isEmpty()) {
            return false;
        }
        return service().tryAutoEquipDice(player, stack);
    }

    /** Subscribes to committed active skills or effect cards targeting or benefiting an ally. */
    public static Runnable observeAllySkillOrCard(java.util.function.BiConsumer<LivingEntity, LivingEntity> listener) {
        return service().observeAllySkillOrCard(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Notifies the host Warp Engine chip that a registered companion teleported.
     */
    public static boolean triggerCompanionWarp(LivingEntity companion, Player owner,
                                               boolean causedByOwnerFollow, boolean usesPortalCooldown) {
        if (companion == null) {
            return false;
        }
        return service().triggerCompanionWarp(companion, owner, causedByOwnerFollow, usesPortalCooldown);
    }
}
