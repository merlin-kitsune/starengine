package com.merlinkitsune.starengine.api.economy;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * 实体钱包注册表：玩家恒走 {@link PlayerWallet}，其他实体按注册顺序匹配。
 *
 * <p>注册 id 相同则替换原绑定并保持顺序；未匹配返回 {@code null}，调用方自行降级。
 * 本类不注册任何注册表条目，只保存运行期策略。
 */
public final class WalletRegistry {
    /** 一个实体钱包绑定。 */
    public static final class Binding {
        private final String id;
        private final Predicate<LivingEntity> matches;
        private final EntityWallet wallet;

        private Binding(String id, Predicate<LivingEntity> matches, EntityWallet wallet) {
            this.id = id;
            this.matches = matches;
            this.wallet = wallet;
        }

        public String id() {
            return id;
        }

        public EntityWallet wallet() {
            return wallet;
        }

        public boolean matches(LivingEntity holder) {
            return matches.test(holder);
        }
    }

    private static final CopyOnWriteArrayList<Binding> BINDINGS = new CopyOnWriteArrayList<>();

    private WalletRegistry() {
    }

    public static void register(String id, Predicate<LivingEntity> matches, EntityWallet wallet) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(matches, "matches");
        Objects.requireNonNull(wallet, "wallet");
        Binding binding = new Binding(id, matches, wallet);
        synchronized (BINDINGS) {
            List<Binding> next = new ArrayList<>(BINDINGS);
            int found = -1;
            for (int i = 0; i < next.size(); i++) {
                if (next.get(i).id.equals(id)) {
                    found = i;
                    break;
                }
            }
            if (found >= 0) {
                next.set(found, binding);
            } else {
                next.add(binding);
            }
            BINDINGS.clear();
            BINDINGS.addAll(next);
        }
    }

    /** 玩家优先；其他实体按注册顺序返回第一个可用钱包。 */
    public static EntityWallet resolve(LivingEntity holder) {
        if (holder == null) {
            return null;
        }
        if (holder instanceof Player) {
            return PlayerWallet.INSTANCE;
        }
        for (Binding binding : BINDINGS) {
            if (binding.matches(holder) && binding.wallet.isAvailable(holder)) {
                return binding.wallet;
            }
        }
        return null;
    }

    public static boolean hasWallet(LivingEntity holder) {
        return resolve(holder) != null;
    }

    public static List<String> ids() {
        List<String> ids = new ArrayList<>();
        for (Binding binding : BINDINGS) {
            ids.add(binding.id);
        }
        return ids;
    }
}
