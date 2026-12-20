package com.merlinkitsune.starengine.component;

/** Loader-independent snapshot supplied by the host after its config is loaded. */
public record GameplayConfigValues(
        boolean giveGuideBookOnFirstJoin,
        int actionbarDurationTicks,
        int actionbarFadeTicks) {
}
