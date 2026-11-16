package com.merlinkitsune.starengine.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.function.Function;

/**
 * 物品数据键 shim:1.21.1 没有 1.20.1 的 {@code ItemStack#getTag()/hasTag()/getOrCreateTag()}
 * (NBT 直挂被组件系统取代),本类改以 <b>{@code DataComponents#CUSTOM_DATA}</b> 为承载容器,
 * 在组件内的 {@link CompoundTag} 里按名字存一个键 —— 对外签名与 1.20.1 版**完全一致**,
 * 消费方({@code ModDataComponents})不用改。
 *
 * <p>调用面与 1.21 的 ItemStack 组件 API 对应:
 * <ul>
 *   <li>{@code stack.get(KEY)} → {@code KEY.get(stack)}</li>
 *   <li>{@code stack.set(KEY, v)} → {@code KEY.set(stack, v)}</li>
 *   <li>{@code stack.has(KEY)} → {@code KEY.has(stack)}</li>
 *   <li>{@code stack.remove(KEY)} → {@code KEY.remove(stack)}</li>
 * </ul>
 * 1.21 的 {@code Item.Properties.component(KEY, v)} 注册默认值由 {@code withItemDefault} 的
 * 按物品默认值承担(未写入组件前读取默认值,与组件默认值行为一致)。
 *
 * <h2>为什么不直接注册真 DataComponentType</h2>
 * <p>库**不注册任何注册表条目**(见 {@code StarEngineLib} 契约),而 {@code DataComponentType}
 * 的注册归属会绑定到注册 mod 的命名空间;把「名字 + Codec」留在 CDATA 内既保持零注册,
 * 也让 1.20.1 / 1.21.1 两平台的同一份消费方源码共用同一套 API。
 */
public final class ItemDataKey<T> {
    private final String name;
    private final Codec<T> codec;
    private final Function<Item, T> itemDefault;

    private ItemDataKey(String name, Codec<T> codec, Function<Item, T> itemDefault) {
        this.name = name;
        this.codec = codec;
        this.itemDefault = itemDefault;
    }

    /** 无默认值键:未写入前 {@link #get} 返回 null。 */
    public static <T> ItemDataKey<T> create(String name, Codec<T> codec) {
        return new ItemDataKey<>(name, codec, null);
    }

    /** 带固定默认值的键。 */
    public static <T> ItemDataKey<T> withDefault(String name, Codec<T> codec, T defaultValue) {
        return new ItemDataKey<>(name, codec, item -> defaultValue);
    }

    /** 带按物品默认值的键(对应 1.21 在 Item.Properties 上注册组件默认值)。 */
    public static <T> ItemDataKey<T> withItemDefault(String name, Codec<T> codec, Function<Item, T> itemDefault) {
        return new ItemDataKey<>(name, codec, itemDefault);
    }

    public String name() {
        return name;
    }

    /** 组件内是否存在该键(不含默认值;对应 1.21 {@code stack.has} 对非默认组件的判定)。 */
    public boolean has(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(name);
    }

    /** 读取:组件值优先,其次按物品默认值,均无则 null。 */
    public T get(ItemStack stack) {
        T stored = read(stack);
        if (stored != null) {
            return stored;
        }
        return itemDefault != null ? itemDefault.apply(stack.getItem()) : null;
    }

    /** 读取:组件值优先,其次 fallback(不走按物品默认值)。 */
    public T getOrDefault(ItemStack stack, T fallback) {
        T stored = read(stack);
        return stored != null ? stored : fallback;
    }

    /** 写入(编解码失败时静默跳过,与组件系统"不可能失败"的宽松语义对齐)。 */
    public void set(ItemStack stack, T value) {
        if (value == null) {
            remove(stack);
            return;
        }
        DataResult<Tag> result = codec.encodeStart(NbtOps.INSTANCE, value);
        result.result().ifPresent(tag -> {
            CompoundTag target = copyTag(stack);
            target.put(name, tag);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(target));
        });
    }

    /** 移除(不是最后一个键时保留组件,避免无谓的组件增删)。 */
    public void remove(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(name)) {
            return;
        }
        CompoundTag target = data.copyTag();
        target.remove(name);
        if (target.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(target));
        }
    }

    private T read(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.contains(name)) {
            return null;
        }
        DataResult<T> parsed = codec.parse(NbtOps.INSTANCE, tag.get(name));
        return parsed.result().orElse(null);
    }

    /** 组件内标签的**副本**(改副本再 set 回去,不触碰组件的共享实例)。 */
    private static CompoundTag copyTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }
}
