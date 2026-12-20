package com.merlinkitsune.starengine.thirdparty;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Apotheosis（神化）精英 / Boss 标记探测 —— 库内**内置**的第三方探针实现（包内可见）。
 *
 * <p><b>判据</b>：Apotheosis 把标记写进实体的持久化数据（{@code Entity#getPersistentData()}）：
 * {@code apoth.boss}（Apothic Invader = 神化 Boss）与 {@code apoth.miniboss}（Apothic Elite = 神化精英），
 * 二者均为 {@code boolean}。未安装该模组时键恒不存在 ⇒ {@code false}。
 *
 * <p>三个平台均通过实体持久数据读取标记。布尔值读取方法随游戏版本变化，按运行时签名选择。
 */
final class ApotheosisMarkers {

    private ApotheosisMarkers() {
    }

    static boolean isEliteOrBoss(LivingEntity entity) {
        if (entity == null) return false;
        CompoundTag data = entity.getPersistentData();
        return Reflection.readBoolean(data, StarengineThirdParty.APOTHEOSIS_BOSS_KEY)
                || Reflection.readBoolean(data, StarengineThirdParty.APOTHEOSIS_MINIBOSS_KEY);
    }

    private static final class Reflection {
        /** {@code CompoundTag#getBooleanOr(String, boolean)}（26.1.2 起存在）。 */
        static final Method GET_BOOLEAN_OR =
                lookup(CompoundTag.class, "getBooleanOr", String.class, boolean.class);

        /** {@code CompoundTag#getBoolean(String)}（1.20.1 / 1.21.1；26.1.2 返回 Optional）。 */
        static final Method GET_BOOLEAN = lookup(CompoundTag.class, "getBoolean", String.class);

        private Reflection() {
        }

        static Method lookup(Class<?> owner, String name, Class<?>... parameterTypes) {
            try {
                return owner.getMethod(name, parameterTypes);
            } catch (NoSuchMethodException | SecurityException ignored) {
                return null;
            }
        }

        static boolean readBoolean(CompoundTag tag, String key) {
            if (GET_BOOLEAN_OR != null) {
                try {
                    return Boolean.TRUE.equals(GET_BOOLEAN_OR.invoke(tag, key, Boolean.FALSE));
                } catch (Exception ignored) {
                    // 落到下一分支
                }
            }
            if (GET_BOOLEAN != null) {
                try {
                    Object value = GET_BOOLEAN.invoke(tag, key);
                    if (value instanceof Boolean) return (Boolean) value;
                    if (value instanceof Optional) {
                        Object unwrapped = ((Optional<?>) value).orElse(null);
                        return Boolean.TRUE.equals(unwrapped);
                    }
                } catch (Exception ignored) {
                    // 读不到即视为未标记
                }
            }
            return false;
        }
    }
}
