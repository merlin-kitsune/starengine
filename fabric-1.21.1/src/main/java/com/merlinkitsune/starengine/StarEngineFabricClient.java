package com.merlinkitsune.starengine;

import com.merlinkitsune.starengine.geckolib.GeckoLibClient;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric 1.21.1 客户端入口：注册 vendored GeckoLib 的<b>客户端资源重载监听</b>。
 * <p>
 * ⚠️ 与 1.20.1 的差异：1.20.1 的 vendored GeckoLib 把「客户端收包器」暴露为
 * {@code GeckoLibNetwork.registerClientReceiverPackets()}，本客户端入口只补那一步；
 * 1.21.1 的引擎改为以下两条通道：
 * <ul>
 *   <li><b>收包器</b>：在 {@code GeckoLibNetworking.init()} → {@code GeckoLibNetworkingFabric}
 *       的 {@code registerPacketInternal(..., isClientBound=true)} 里、由
 *       {@code GeckoLibServices.PLATFORM.isPhysicalClient()} 守卫调
 *       {@code GeckoLibClient.registerPacket(...)} ⇒ <b>由 main 入口点覆盖</b>，此处不需再调。</li>
 *   <li><b>模型/动画缓存重载监听</b>：{@code GeckoLibClient.init()} —— Fabric 的
 *       {@code ResourceManagerHelper} 只能挂客户端，故必须放在 client entrypoint。</li>
 * </ul>
 * <p>若不注册重载监听：客户端不会在资源重载时重建 GeoModel/动画缓存，模型改动要重启游戏才生效。
 */
public final class StarEngineFabricClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("StarEngine-GeckoLib");

    @Override
    public void onInitializeClient() {
        LOGGER.info("StarEngineFabricClient: registering GeckoLib client resource-reload listener");
        GeckoLibClient.init();
        LOGGER.info("StarEngineFabricClient: GeckoLib client resource-reload listener registered");
    }
}
