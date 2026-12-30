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
import com.merlinkitsune.starengine.api.combat.damage.DamageHook;
import com.merlinkitsune.starengine.api.combat.damage.DamagePhase;
import com.merlinkitsune.starengine.api.combat.damage.HookHandle;
import com.merlinkitsune.starengine.api.content.chip.ChipCategory;
import com.merlinkitsune.starengine.api.content.chip.ChipDescriptor;
import com.merlinkitsune.starengine.api.content.chip.ChipSchool;
import com.merlinkitsune.starengine.api.content.sign.SignDescriptor;
import com.merlinkitsune.starengine.api.economy.EntityWallet;
import com.merlinkitsune.starengine.api.target.TargetType;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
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
 * Astral Dice 门面的实现契约（SPI）。
 *
 * <p>由主模组实现并在初始化期安装；附属模组<b>不应实现本接口</b>，只调用 {@link AstralDiceApi}。
 * 每个方法的语义、副作用与侧别约束与门面同名方法一致。
 **/
public interface AstralDiceService {
    PackAccess pack();

    /** True only for hosts implementing the complete pre.2 companion and research contract. */
    default boolean supportsCompanionsAndResearch() { return false; }

    private static UnsupportedOperationException outdatedHost() {
        return new UnsupportedOperationException("Companion and research services require Astral Dice 2.0.0-pre.2 or newer");
    }

    default void registerResearchProject(ResearchProjects.Project project) { throw outdatedHost(); }
    /** @since 2.0.0-pre.6 */
    default java.util.OptionalInt defensePowerBeforeRolls(net.minecraft.world.entity.LivingEntity target) {
        return java.util.OptionalInt.empty();
    }

    default boolean supportsEquipmentSources() { return false; }
    default EquipmentAccess equipment() {
        throw new UnsupportedOperationException("Equipment sources require Astral Dice 2.0.0-pre.9 or newer");
    }
    default ResearchAccess research() { throw outdatedHost(); }
    default EntityActions entityActions() { throw outdatedHost(); }
    default CompanionResources companionResources() { throw outdatedHost(); }
    default GlobalEventAccess globalEvents() { throw outdatedHost(); }


    DiceTierView registerDiceTierView(
            String id, Supplier<Item> item, int cardSlots, IntUnaryOperator chipSlots);
    DiceTierView diceTierView(String id);
    List<DiceTierView> diceTierViews();
    SignDescriptor registerSign(String id, String school, int activeCooldownTicks);
    SignDescriptor sign(String id);
    ChipDescriptor registerChip(String id, ChipSchool school, ChipCategory category,
                                              int price, int weight);
    ChipDescriptor chip(String id);
    ChipShopRollSettings chipShopRollSettings();
    void setChipShopRollSettings(ChipShopRollSettings settings);
    void registerWallet(String id, Predicate<LivingEntity> matches, EntityWallet wallet);
    HookHandle registerDamageHook(DamagePhase phase, int priority, DamageHook hook);
    List<SignDescriptor> signs();
    List<ChipDescriptor> chips();
    List<String> signIds();
    List<String> chipIds();
    List<String> diceTierIds();
    boolean isContentFrozen();
    boolean walletAvailable(LivingEntity entity);
    long walletBalance(LivingEntity entity);
    boolean walletHasBalance(LivingEntity entity, long amount);
    boolean walletDeposit(LivingEntity entity, long amount);
    boolean walletWithdraw(LivingEntity entity, long amount);
    boolean walletTransfer(LivingEntity from, LivingEntity to, long amount);
    DamageCategory damageCategory(DamageSource source);
    default DamageCategory damageCategory(DamageSource source, LivingEntity target) { throw outdatedHost(); }
    HookHandle registerDamageHook(DamageCategory category, DamagePhase phase, int priority,
                                                DamageHook hook);
    CombatStatHandle registerCombatStatHook(CombatStat stat, CombatStatStage stage, int priority,
                                                         CombatStatHook hook);
    void registerPlayerLike(String id, PlayerLikeHandler handler);
    void registerPlayerLike(String namespace, String path, PlayerLikeHandler handler);
    boolean isPlayerLike(LivingEntity entity);
    boolean matchesPlayerSelection(TargetType type, Player selector, LivingEntity target);
    boolean supportsPlayerLikeCapability(LivingEntity entity, PlayerLikeCapability capability);
    boolean giveCardTo(ServerPlayer giver, LivingEntity receiver, ItemStack card);
    boolean giveItemTo(LivingEntity receiver, ItemStack stack);
    boolean isDiceItem(ItemStack stack);
    boolean isCardItem(ItemStack stack);
    int diceStarLevel(ItemStack stack);
    int diceCardSlots(ItemStack stack);
    int diceChipSlots(ItemStack stack);
    boolean hasDiceTier(ItemStack stack);
    DiceLoadout diceLoadout(ItemStack dice);
    boolean equipCard(ItemStack dice, ItemStack card, Player owner);
    boolean canEquipCard(ItemStack dice, ItemStack card, Player owner);
    int unequipAllCards(ItemStack dice, LivingEntity holder);
    boolean useCardOn(LivingEntity user, ItemStack card);
    boolean openCardInventory(ServerPlayer player);
    void refreshDiceChipSlots(LivingEntity holder);
    boolean isSignItem(ItemStack stack);
    boolean activateSign(ItemStack stack, LivingEntity holder);
    boolean hasDiceBlessing(LivingEntity entity);
    void registerDiceCombatParticipant(String owner, Predicate<LivingEntity> predicate);
    boolean isDiceCombatParticipant(LivingEntity entity);
    void clearDiceCombatParticipantsForTests();
    void registerPlayerLikeWallet(String id, Predicate<LivingEntity> matches, PlayerLikeWallet wallet);
    PlayerLikeWallet playerLikeWallet(LivingEntity holder);
    boolean isPlayerLikeWalletAvailable(LivingEntity holder);
    long playerLikeWalletBalance(LivingEntity holder);
    boolean playerLikeWalletWithdraw(LivingEntity holder, int amount);
    boolean playerLikeWalletDeposit(LivingEntity holder, int amount);
    boolean registerHostileProbe(Predicate<Entity> probe);
    boolean isHostileTarget(Entity target);
    boolean isHostileTarget(Entity viewer, Entity target);
    void registerAttackModifier(AttackPowerModifier modifier);
    void registerDefenseModifier(DefensePowerModifier modifier);
    void registerExtraDamageModifier(ExtraDamageModifier modifier);
    void registerVictimDamageModifier(VictimDamageModifier modifier);
    void registerDiceCombatFactor(DiceCombatFactor modifier);
    void registerSpellDamageMatcher(SpellDamageMatcher modifier);
    void registerSpellDamageModifier(SpellDamageModifier modifier);
    boolean startTargetSelection(ServerPlayer player, String actionId);
    boolean isSelectingTarget(Player player);
    int targetSelectionToken(Player player);
    void confirmTargetSelection(ServerPlayer player, int token, int targetId);
    void cancelTargetSelection(ServerPlayer player, int token);
    int startCardChoice(ServerPlayer player, int slotCount, CardChoiceType type,
                                      Consumer<List<ItemStack>> callback);
    int startCardChoice(ServerPlayer player, int slotCount, int minSlots, CardChoiceType type,
                                      Consumer<List<ItemStack>> callback);
    void registerAstralEvent(AstralEvent event);
    AstralEvent astralEvent(String eventId);
    boolean triggerAstralEvent(Player triggerer, String eventId, AstralEventTrigger source);
    boolean triggerAstralEvent(Player triggerer, Player tierOwner, String eventId,
                                             AstralEventTrigger source);
    void registerCombatResolutionListener(CombatResolutionListener listener);
    int effectLevel(LivingEntity entity, String effectId);
    int effectRemainingTicks(LivingEntity entity, String effectId);
    boolean applyAstralEffect(LivingEntity entity, String effectId, int durationTicks, int amplifier);
    Set<String> astralEffectIds();
    boolean isStarCoin(ItemStack stack);
    long starCoinValue(ItemStack stack);
    long countCarriedStarCoins(Player player);
    long depositCarriedStarCoins(Player player);
    boolean giveItemToPlayer(Player player, ItemStack stack);
    boolean walletFeatureEnabled();
    boolean autoDepositOnObtain();
    int actionBarDurationTicks();
    int actionBarFadeTicks();
    void freezeContent();
    /** COMBAT/EFFECT 走物品标签，ANY 走任意卡牌。 */
    boolean matchesCardChoice(CardChoiceType type, ItemStack stack);

    /** Registration API for addon chapters and entries in Mimi's Design Guide. */
    default MimiGuideApi guide() { throw outdatedHost(); }

    /** Registers a full addon chip specification (including equip scope and shop icon). */
    default void registerAddonChip(AddonChipSpec spec) { throw outdatedHost(); }
    default List<AddonChipSpec> addonChips() { return List.of(); }
    default ChipEquipScope chipEquipScope(ItemStack stack) { return ChipEquipScope.BOTH; }
    default boolean canEquipChip(LivingEntity holder, ItemStack stack) {
        if (holder == null || stack == null || stack.isEmpty()) {
            return false;
        }
        ChipEquipScope scope = chipEquipScope(stack);
        return holder instanceof Player ? scope.allowsOwner() : scope.allowsMaid();
    }

    /** Registers an addon card offer for the Card Shop. */
    default void registerCardShopOffer(AddonCardShopSpec spec) { throw outdatedHost(); }
    default List<AddonCardShopSpec> addonCardShopOffers() { return List.of(); }

    /**
     * Registers a dice tier with an explicit tier level ({@code 0..4}, e.g. diamond=2, netherite=3;
     * {@code -1} unspecified). Keeps the 4-argument overload untouched for backwards compatibility.
     */
    default DiceTierView registerDiceTierView(
            String id, Supplier<Item> item, int cardSlots, IntUnaryOperator chipSlots, int tierLevel) {
        throw outdatedHost();
    }
    /** Returns the registered dice tier level ({@code 0..4}), or {@code -1} if unspecified/unsupported. */
    default int diceTierLevel(ItemStack stack) { return -1; }

    /** Registers an addon combat card specification. */
    default void registerCombatCard(AddonCombatCardSpec spec) { throw outdatedHost(); }
    /** Registers an addon effect card specification. */
    default void registerEffectCard(AddonEffectCardSpec spec) { throw outdatedHost(); }
    default List<AddonCombatCardSpec> addonCombatCards() { return List.of(); }
    default List<AddonEffectCardSpec> addonEffectCards() { return List.of(); }

    /** Registers an addon sign specification. */
    default void registerAddonSign(AddonSignSpec spec) { throw outdatedHost(); }
    default List<AddonSignSpec> addonSigns() { return List.of(); }
    default boolean isAddonSign(ItemStack stack) { return false; }

    /** Registers a custom Astral Anvil upgrade handler under a stable string ID. */
    default void registerAnvilUpgrade(String id, AnvilUpgradeHandler handler) { throw outdatedHost(); }
    /** Immutable snapshot of registered Astral Anvil upgrade handlers keyed by ID. */
    default Map<String, AnvilUpgradeHandler> anvilUpgrades() { return Map.of(); }

    /** Maps Astral rarity tier index (1=rare, 2=epic, 3=legendary, 4=pinnacle, 5=bizarre) to MC Rarity. */
    default net.minecraft.world.item.Rarity astralRarity(int tier) {
        return tier >= 2 ? net.minecraft.world.item.Rarity.EPIC : net.minecraft.world.item.Rarity.RARE;
    }

    /** Subscribes to committed active sign activations for both players and registered companions. */
    default Runnable observeSignActivation(java.util.function.BiConsumer<LivingEntity, ItemStack> listener) {
        return () -> {};
    }

    /** Reduces the holder's active sign cooldown by a fraction of its max cooldown (clamped to now). */
    default boolean reduceSignCooldownByMaxFraction(LivingEntity holder, double fraction) {
        return false;
    }

    /** Subscribes to newly granted counter charges on any living entity. */
    default Runnable observeCounterGranted(java.util.function.ObjIntConsumer<LivingEntity> listener) {
        return () -> {};
    }

    /** Quietly grants counter charges without re-firing {@link #observeCounterGranted}. */
    default boolean grantCounterCharges(LivingEntity target, int amount) {
        return false;
    }

    /** Captures an owner's non-base combat bonuses for single-direction mirroring. */
    default OwnerCombatSnapshot combatBonusSnapshot(Player owner) {
        return OwnerCombatSnapshot.EMPTY;
    }

    /** True while evaluating {@link #combatBonusSnapshot(Player)} on the current thread. */
    default boolean isCombatSnapshotActive() {
        return false;
    }

    /** Sets or clears a transient flat attack power bonus modifier on {@code entity}. */
    default void setTransientAttackBonus(LivingEntity entity, String key, int points) {}

    /** Sets or clears a transient flat defense power bonus modifier on {@code entity}. */
    default void setTransientDefenseBonus(LivingEntity entity, String key, int points) {}

    /** Forwards an addon dice item's Curios onEquip lifecycle into the host dice manager. */
    default void onAddonDiceEquip(LivingEntity holder, ItemStack prevStack, ItemStack stack) {}

    /** Forwards an addon dice item's Curios onUnequip lifecycle into the host dice manager. */
    default void onAddonDiceUnequip(LivingEntity holder, ItemStack newStack, ItemStack stack) {}

    /** Forwards an addon dice item's Curios tick lifecycle into the host dice manager. */
    default void onAddonDiceTick(LivingEntity holder, ItemStack stack) {}

    /** Attempts to shift-right-click auto-equip a dice stack into the player's dice Curios slot. */
    default boolean tryAutoEquipDice(Player player, ItemStack stack) { return false; }

    /** Subscribes to committed active skills or effect cards targeting or benefiting an ally. */
    default Runnable observeAllySkillOrCard(java.util.function.BiConsumer<LivingEntity, LivingEntity> listener) {
        return () -> {};
    }

    /**
     * Notifies the host Warp Engine chip that a registered companion teleported.
     *
     * @param companion           the companion entity that teleported
     * @param owner               the companion's online owner (required when {@code causedByOwnerFollow} is true)
     * @param causedByOwnerFollow true if the teleport was a follow-owner teleport (only triggers if owner recently
     *                            performed a qualifying teleport such as Ender Pearl, Waystone, Portal, Ender Dice, or skill)
     * @param usesPortalCooldown  true if a direct companion teleport should share the 3:00 portal/waystone cooldown
     * @return true if Warp Engine triggered and granted Charge + Speed
     */
    default boolean triggerCompanionWarp(LivingEntity companion, Player owner,
                                         boolean causedByOwnerFollow, boolean usesPortalCooldown) {
        return false;
    }
}
