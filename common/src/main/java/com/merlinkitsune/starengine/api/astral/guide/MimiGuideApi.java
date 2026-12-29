package com.merlinkitsune.starengine.api.astral.guide;

import java.util.List;

/**
 * Registration API for addon chapters and entries in Mimi's Design Guide.
 *
 * <p>All IDs and paths are pure strings so shared code stays independent of {@code ResourceLocation}
 * / {@code Identifier} and client-only classes. Register entries during setup before {@link #isFrozen()}.
 */
public interface MimiGuideApi {

    /** Registers an addon content source. Rejects duplicates or calls after freeze. */
    void registerSource(GuideSource source);

    /** Registers a chapter belonging to a registered source. Rejects calls after freeze. */
    void registerChapter(GuideChapter chapter);

    /** Registers an entry targeting a built-in category or registered chapter. Rejects calls after freeze. */
    void registerEntry(GuideEntry entry);

    /** Immutable snapshot of registered sources in registration order. */
    List<GuideSource> sources();

    /** Immutable snapshot of registered chapters in registration order. */
    List<GuideChapter> chapters();

    /** Immutable snapshot of registered entries in registration order. */
    List<GuideEntry> entries();

    /** Returns {@code true} once guide registrations have frozen and mutations are rejected. */
    boolean isFrozen();
}
