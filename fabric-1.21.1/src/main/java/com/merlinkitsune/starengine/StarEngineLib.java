package com.merlinkitsune.starengine;

import com.merlinkitsune.starengine.geckolib.GeckoLib;
import net.fabricmc.api.ModInitializer;

/**
 * StarEngine / Fabric 1.21.1 入口。
 *
 * <p>本库**不注册任何注册表条目**（物品/效果/附件/数据组件全部留在消费方 mod），
 * 因此搬迁不会改变任何 {@code ResourceLocation} 归属、不破坏存档与数据包。
 * 入口存在只为：1) 让库成为独立可加载的 mod（Fabric Loader 需要一个 {@code main} entrypoint）；
 * 2) 注入平台存储实现与库自带命令。
 *
 * <p><b>持久化后端</b>：钱包余额用 <b>Fabric API 自带的 Data Attachment API</b>
 * （{@code fabric-data-attachment-api-v1}，随 fabric-api 分发 ⇒ **零第三方前置**），
 * 由 {@link com.merlinkitsune.starengine.economy.FabricEconomyStorage} 在 {@link #onInitialize()}
 * 里注入。附件的静态初始化即完成注册，不需要 CCA 那样的独立 entrypoint。
 *
 * <p>⚠️ 1.21.1 相对 1.20.1 的入口差异：vendored GeckoLib 的 fabric 入口类被 vendor 脚本改成了
 * <b>静态</b>{@code GeckoLib.init()}（原上游 {@code GeckoLib implements ModInitializer} 的
 * {@code onInitialize()}）—— 因为本库自己就是那个 entrypoint，不能有两个。
 */
public final class StarEngineLib implements ModInitializer {
    public static final String MODID = "starengine";

    @Override
    public void onInitialize() {
        // vendored GeckoLib：常量/服务装配 + 网络 payload 注册（含客户端收包器，见 GeckoLibNetworkingFabric）
        GeckoLib.init();
        // 平台工厂：安装 Fabric 钱包存储（Fabric API 附件 + copyOnDeath 死亡复制）
        com.merlinkitsune.starengine.platform.StarEnginePlatforms.install(
                new com.merlinkitsune.starengine.platform.FabricPlatform());
        // 注册 /starcoin add|set|remove|get|rank（FAPI CommandRegistrationCallback）
        com.merlinkitsune.starengine.economy.FabricEconomyStorage.registerCommands();
        // 平台事件桥：Fabric API 的 PlayerBlockBreakEvents.BEFORE / ServerPlayerEvents.COPY_FROM
        com.merlinkitsune.starengine.platform.FabricEventWiring.register();
    }
}
