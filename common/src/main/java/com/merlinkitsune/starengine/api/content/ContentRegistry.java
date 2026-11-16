package com.merlinkitsune.starengine.api.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 按插入顺序保存内容描述符的通用注册表。
 *
 * <p>本类不依赖任何加载器或 Minecraft 注册表：附属模组先登记描述符，再由消费方把自己的
 * 物品/方块/数据包条目绑定到描述符 id。{@link #freeze()} 之后禁止再增删，便于运行期稳定遍历。
 *
 * <p>注册是幂等的：同一个 id 再次登记会替换旧值并保留原位置；{@link #remove(String)} 返回被删除项。
 * 本类不注册任何 {@code ResourceLocation}，因此不会改变存档或数据包归属。
 *
 * @param <T> 描述符类型
 */
public final class ContentRegistry<T extends ContentDescriptor> {
    private final String name;
    private final Map<String, T> entries = new LinkedHashMap<>();
    private boolean frozen;

    public ContentRegistry(String name) {
        this.name = Objects.requireNonNull(name, "name");
    }

    public String name() {
        return name;
    }

    /** 登记或替换一项；已冻结时抛 {@link IllegalStateException}。 */
    public synchronized T register(T value) {
        Objects.requireNonNull(value, "value");
        String id = Objects.requireNonNull(value.id(), "id");
        if (id.isEmpty()) {
            throw new IllegalArgumentException("content id must not be empty");
        }
        if (frozen) {
            throw new IllegalStateException("content registry " + name + " is frozen");
        }
        return entries.put(id, value);
    }

    /** 与 {@link #register(ContentDescriptor)} 同义，便于表达“替换”。 */
    public synchronized T replace(T value) {
        return register(value);
    }

    /** 删除一项；已冻结时抛 {@link IllegalStateException}。 */
    public synchronized T remove(String id) {
        if (frozen) {
            throw new IllegalStateException("content registry " + name + " is frozen");
        }
        return entries.remove(id);
    }

    public synchronized T get(String id) {
        return id == null ? null : entries.get(id);
    }

    public synchronized boolean contains(String id) {
        return id != null && entries.containsKey(id);
    }

    /** 按插入顺序返回快照；调用方修改返回值不会影响注册表。 */
    public synchronized List<T> all() {
        return Collections.unmodifiableList(new ArrayList<>(entries.values()));
    }

    public synchronized List<String> ids() {
        return Collections.unmodifiableList(new ArrayList<>(entries.keySet()));
    }

    public synchronized int size() {
        return entries.size();
    }

    /** 冻结注册表；冻结后 {@link #register} / {@link #remove} 会抛异常。 */
    public synchronized void freeze() {
        frozen = true;
    }

    public synchronized boolean isFrozen() {
        return frozen;
    }
}
