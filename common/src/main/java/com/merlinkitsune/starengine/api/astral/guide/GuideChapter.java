package com.merlinkitsune.starengine.api.astral.guide;

import java.util.Objects;

/**
 * Declares an addon chapter in Mimi's Design Guide.
 *
 * @param sourceId       registered {@link GuideSource#sourceId()} owning this chapter
 * @param chapterId      unique chapter identifier within the guide
 * @param titleKey       translation key for the chapter title
 * @param coverTexture   cover texture string (nullable; normalized to "")
 * @param afterChapterId optional chapter ID after which to insert this chapter (nullable; blank normalized to null)
 * @param order          relative ordering tie-breaker (ascending)
 * @param jsonBasePath   base resource path for this chapter's localized JSON pages
 */
public record GuideChapter(
        String sourceId,
        String chapterId,
        String titleKey,
        String coverTexture,
        String afterChapterId,
        int order,
        String jsonBasePath
) {
    public GuideChapter {
        if (sourceId == null || sourceId.isBlank()) {
            throw new IllegalArgumentException("sourceId must not be blank");
        }
        if (chapterId == null || chapterId.isBlank()) {
            throw new IllegalArgumentException("chapterId must not be blank");
        }
        if (titleKey == null || titleKey.isBlank()) {
            throw new IllegalArgumentException("titleKey must not be blank");
        }
        coverTexture = Objects.requireNonNullElse(coverTexture, "");
        if (afterChapterId != null && afterChapterId.isBlank()) {
            afterChapterId = null;
        }
        if (jsonBasePath == null || jsonBasePath.isBlank()) {
            throw new IllegalArgumentException("jsonBasePath must not be blank");
        }
    }
}
