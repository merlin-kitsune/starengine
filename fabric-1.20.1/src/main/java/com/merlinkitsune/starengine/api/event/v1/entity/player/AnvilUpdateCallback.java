package com.merlinkitsune.starengine.api.event.v1.entity.player;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.core.MutableInt;
import com.merlinkitsune.starengine.api.event.core.MutableValue;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 铁砧每次重算结果时触发（{@code AnvilMenu#createResult} 开头）。
 *
 * <p><b>返回值语义（务必按序判断）</b>：
 * <ul>
 *   <li>{@link EventResult#PASS} —— 不干预，直接放行原版计算（写进 {@code output} / {@code xpCost} /
 *       {@code materialCost} 的值**全部被丢弃**）；</li>
 *   <li>其余结果 —— 取消原版计算，再用 {@code output} / {@code xpCost} / {@code materialCost}
 *       的当前值写回菜单；其中 {@code getAsBoolean()} 为 {@code false}（{@code DENY} / {@code INTERRUPT}）
 *       时只取消、不写回（= 无产出）。</li>
 * </ul>
 *
 * <p>因此「想产出自己的结果」必须返回 {@link EventResult#ALLOW}。
 */
@FunctionalInterface
public interface AnvilUpdateCallback {
    /** 全局唯一实例，监听器在这里注册。 */
    EventInvoker<AnvilUpdateCallback> EVENT = new EventInvoker<>();

    EventResult onAnvilUpdate(ItemStack left, ItemStack right, MutableValue<ItemStack> output, String name,
                              MutableInt xpCost, MutableInt materialCost, Player player);

    /** 按注册顺序派发，第一个非 {@link EventResult#PASS} 的结果即最终结果。 */
    static EventResult fire(ItemStack left, ItemStack right, MutableValue<ItemStack> output, String name,
                            MutableInt xpCost, MutableInt materialCost, Player player) {
        EventResult[] result = {EventResult.PASS};
        EVENT.post(listener -> {
            if (result[0].isPass()) {
                result[0] = listener.onAnvilUpdate(left, right, output, name, xpCost, materialCost, player);
            }
        });
        return result[0];
    }
}
