package com.merlinkitsune.starengine.event;

import com.merlinkitsune.starengine.api.event.core.EventInvoker;
import java.util.function.Function;

/**
 * 把 {@link EventInvoker#post(java.util.function.Consumer)} 转成"有返回值"的形式。
 *
 * <p>core 的 {@code EventInvoker} 只提供 {@code post(Consumer)}（无返回值），而 mixin 侧需要回调的
 * {@code EventResult}。这里用一个单元素数组做可变捕获，按注册顺序依次调用；没有监听器时返回 {@code defaultValue}。
 */
public final class EventPoster {

    private EventPoster() {
    }

    public static <L, R> R post(EventInvoker<L> invoker, Function<L, R> action, R defaultValue) {
        Object[] holder = {defaultValue};
        invoker.post(listener -> holder[0] = action.apply(listener));
        @SuppressWarnings("unchecked")
        R result = (R) holder[0];
        return result;
    }
}
