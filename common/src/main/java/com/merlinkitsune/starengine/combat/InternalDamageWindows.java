package com.merlinkitsune.starengine.combat;

/**
 * 范围波及和反击不算主动攻击，避免被动伤害制造个人敌对关系。
 * 由持有这两种伤害上下文的宿主安装判定器，未安装时均返回 false。
 */
public final class InternalDamageWindows {

    /** 判定器:入参无用,实现方直接读自己的窗口状态。 */
    @FunctionalInterface
    public interface Probe {
        boolean isInternal();
    }

    private static volatile Probe aoeProbe = () -> false;
    private static volatile Probe counterProbe = () -> false;

    private InternalDamageWindows() {
    }

    /**
     * 注入两条窗口判定(消费方启动时调用一次)。
     *
     * @param aoeProbe     是否处于「本模组内部范围/波及伤害」窗口
     * @param counterProbe 是否处于「反击注入」窗口
     */
    public static void install(Probe aoeProbe, Probe counterProbe) {
        InternalDamageWindows.aoeProbe = (aoeProbe != null) ? aoeProbe : () -> false;
        InternalDamageWindows.counterProbe = (counterProbe != null) ? counterProbe : () -> false;
    }

    /** 当前是否处于内部范围/波及伤害窗口。 */
    public static boolean isInternalAoe() {
        return aoeProbe.isInternal();
    }

    /** 当前是否处于反击注入窗口。 */
    public static boolean isInCounterChain() {
        return counterProbe.isInternal();
    }
}
