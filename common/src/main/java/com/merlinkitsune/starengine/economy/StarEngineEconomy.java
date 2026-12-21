package com.merlinkitsune.starengine.economy;

import java.util.OptionalLong;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;

/**
 * StarEngine 的**玩家余额账本 API**（对外入口,供本库消费方与第三方模组调用）。
 *
 * <p>语义与既有经济类模组的通行做法一致（但代码为**独立实现**,不参考任何第三方源码）:
 * <ul>
 *   <li>余额是**玩家级**的单一数值（单位由消费方定义 —— 本模组里是「星币」,1 星币 = 1,1 星币袋 = 9）;</li>
 *   <li>所有写操作都在**服务端**执行并**钳到 ≥ 0**;**扣除前必须校验余额**,校验失败时状态零改动;</li>
 *   <li>余额**不受死亡掉落影响**（随玩家数据保留,见 {@link EconomyStorage} 的死亡语义说明）;</li>
 *   <li>由宿主同步余额。客户端不应调用写接口。</li>
 * </ul>
 *
 * <p><b>给第三方模组（如 FTB 任务/经济联动）</b>:直接使用下面的静态方法即可,
 * 不依赖任何注册表条目或数据组件;存储未安装时，
 * 传统余额查询返回 0，{@link #tryGetBalance(Player)} 返回空值，写接口返回 false，**不会抛异常**,便于调用方安全降级。
 *
 * <p>⚠️ 本类只做「余额算术 + 委派存储」,不含任何物品概念(星币/星币袋的物品折算留在消费方),
 * 以保证库层与具体模组的货币物品解耦。
 */
public final class StarEngineEconomy {

    private static EconomyStorage storage;

    private StarEngineEconomy() {
    }

    /** 平台侧注入存储实现（各平台入口构造时调用一次;重复调用以最后一次为准）。 */
    public static void installStorage(EconomyStorage impl) {
        storage = impl;
    }

    /** 平台存储是否就绪。 */
    public static boolean isAvailable() {
        return storage != null && storage.isAvailable();
    }

    /** 读取余额（不可用时返回 0;实现保证不为负）。 */
    public static long getBalance(Player player) {
        if (!isAvailable() || player == null) return 0L;
        return Math.max(0L, storage.getBalance(player));
    }

    /**
     * 查询同一存储实例上的有效余额。已确认的空账户返回 {@code OptionalLong.of(0)}。
     * 玩家缺失、存储不可用、读数非法或存储读取抛出运行时异常时返回空值。
     * 空值不能作为写回、退款或重试的依据。此查询不锁定余额，也不保证跨账户原子性。
     */
    public static OptionalLong tryGetBalance(Player player) {
        return tryRead(storage, player);
    }

    // 预检与实际写入固定使用同一个存储。只把读前失败折为拒绝，写入异常仍须调用方对账。
    private static OptionalLong tryRead(EconomyStorage current, Player player) {
        if (current == null || player == null) return OptionalLong.empty();
        try {
            if (!current.isAvailable()) return OptionalLong.empty();
            OptionalLong value = current.readBalance(player);
            return value == null || value.orElse(-1L) < 0L ? OptionalLong.empty() : value;
        } catch (RuntimeException unavailable) {
            return OptionalLong.empty();
        }
    }

    /** 余额是否足够。 */
    public static boolean hasBalance(Player player, long amount) {
        return amount >= 0L && getBalance(player) >= amount;
    }

    /** 直接设置余额（钳到 ≥ 0;不可用时返回 false）。 */
    public static boolean setBalance(Player player, long amount) {
        if (!isAvailable() || player == null) return false;
        storage.writeBalance(player, Math.max(0L, amount));
        return true;
    }

    /** 存入。拒绝负数、无效余额与溢出，不覆盖原余额。 */
    public static boolean deposit(Player player, long amount) {
        EconomyStorage current = storage;
        if (amount < 0L) return false;
        long before = tryRead(current, player).orElse(-1L);
        if (before < 0L || amount > Long.MAX_VALUE - before) return false;
        if (amount == 0L) return true;
        current.writeBalance(player, before + amount);
        return true;
    }

    /** 取出（负数拒绝、余额不足拒绝;成功才改动状态）。 */
    public static boolean withdraw(Player player, long amount) {
        EconomyStorage current = storage;
        if (amount < 0L) return false;
        long before = tryRead(current, player).orElse(-1L);
        if (before < amount) return false;
        if (amount == 0L) return true;
        current.writeBalance(player, before - amount);
        return true;
    }

    /** 付款前同时核对双方余额和收款容量。平台存储仍按顺序执行两次写入。 */
    public static boolean transfer(Player from, Player to, long amount) {
        EconomyStorage current = storage;
        if (current == null || from == null || to == null || from == to || amount < 0L
                || from.getUUID().equals(to.getUUID())) return false;
        long source = tryRead(current, from).orElse(-1L);
        if (source < amount) return false;
        long target = tryRead(current, to).orElse(-1L);
        if (target < 0L || amount > Long.MAX_VALUE - target) return false;
        if (amount == 0L) return true;
        current.writeBalance(from, source - amount);
        current.writeBalance(to, target + amount);
        return true;
    }

    /** 离线玩家余额（排行榜用;不可用或读不到返回 0）。 */
    public static long getOfflineBalance(MinecraftServer server, UUID playerId) {
        if (!isAvailable() || server == null || playerId == null) return 0L;
        return Math.max(0L, storage.readOfflineBalance(server, playerId));
    }

    /** 离线玩家名称（排行榜用;读不到返回 {@code null},调用方自行退化为 UUID 文本）。 */
    public static String getOfflineName(MinecraftServer server, UUID playerId) {
        if (!isAvailable() || server == null || playerId == null) return null;
        return storage.readOfflineName(server, playerId);
    }
}
