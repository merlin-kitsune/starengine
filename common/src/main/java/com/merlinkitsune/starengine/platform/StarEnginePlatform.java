package com.merlinkitsune.starengine.platform;

import com.merlinkitsune.starengine.economy.EconomyStorage;

/**
 * 平台工厂：common 只依赖本接口，五个平台子项目提供实现。
 *
 * <p>本接口只暴露平台必需的能力；平台专有类（Curios、Fabric 事件、加载器标签等）仍留在
 * 各平台子项目，由具体的消费方或适配器使用。
 */
public interface StarEnginePlatform {
    /** 平台/加载器标识，仅用于日志与诊断。 */
    String id();

    /** 当前平台的钱包存储。 */
    EconomyStorage economyStorage();

    /** 安装平台服务；重复调用以最后一次为准。 */
    default void install() {
        com.merlinkitsune.starengine.economy.StarEngineEconomy.installStorage(economyStorage());
    }
}
