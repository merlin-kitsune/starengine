package com.merlinkitsune.starengine.api.event.core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * 极简事件分发器：只负责「按注册顺序依次调用」。
 *
 * <p>刻意不做的事（需要时由监听器自己在回调里判断）：
 * <ul>
 *   <li>没有优先级 / phase 概念；</li>
 *   <li>不做去重 —— 同一个监听器注册两次就会收到两次；</li>
 *   <li>不吞异常 —— 某个监听器抛异常会中断本次 {@link #post(Consumer)} 并向调用方传播。</li>
 * </ul>
 *
 * <p>监听器容器是 {@link CopyOnWriteArrayList}：{@link #register(Object)} 与
 * {@link #post(Consumer)} 可以并发（在回调期间注册是安全的），代价是注册 O(n)、遍历 O(1)。
 *
 * <p>本类型不依赖 Minecraft，五个平台子项目共用。
 *
 * @param <T> 监听器类型
 */
public class EventInvoker<T> {
    private final List<T> listeners = new CopyOnWriteArrayList<>();

    /** 注册一个监听器；{@code null} 被忽略，不做去重。 */
    public void register(T listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    /** 按注册顺序把每个监听器交给 {@code action}。 */
    public void post(Consumer<T> action) {
        for (T listener : listeners) {
            action.accept(listener);
        }
    }

    /** 是否没有任何监听器。 */
    public boolean isEmpty() {
        return listeners.isEmpty();
    }
}
