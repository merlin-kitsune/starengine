package com.merlinkitsune.starengine;

import com.merlinkitsune.starengine.geckolib.network.GeckoLibNetwork;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric 客户端入口：注册 vendored GeckoLib 的客户端收包器。
 * <p>
 * 1.20.1 上游把 {@code GeckoLibNetwork.registerClientReceiverPackets()} 放在 example 包的
 * ClientListener 里（本库 vendor 时排除了 example），所以必须由库自己补上。
 * 不注册的后果：服务端发来的 {@code starengine:entity_anim_trigger_sync} 会以
 * {@code Unknown custom packed identifier} 被丢弃，triggerAnim 只在服务端生效、客户端动画不动。
 */
public final class StarEngineFabricClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("StarEngine-GeckoLib");

    @Override
    public void onInitializeClient() {
        LOGGER.info("StarEngineFabricClient: registering GeckoLib client packet receivers");
        GeckoLibNetwork.registerClientReceiverPackets();
        LOGGER.info("StarEngineFabricClient: GeckoLib client packet receivers registered");
    }
}
