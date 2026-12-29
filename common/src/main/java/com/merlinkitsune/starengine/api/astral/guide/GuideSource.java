package com.merlinkitsune.starengine.api.astral.guide;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Declares an addon content source contributing chapters or entries to Mimi's Design Guide.
 *
 * @param sourceId          unique source identifier (non-blank)
 * @param displayNameKey    translation key for the source label (non-blank)
 * @param fallbackName      fallback label when the translation key is missing (nullable; normalized to "")
 * @param resourceNamespace resource namespace hosting this source's JSON and textures
 */
public record GuideSource(
        String sourceId,
        String displayNameKey,
        String fallbackName,
        String resourceNamespace
) {
    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");

    public GuideSource {
        if (sourceId == null || sourceId.isBlank()) {
            throw new IllegalArgumentException("sourceId must not be blank");
        }
        if (displayNameKey == null || displayNameKey.isBlank()) {
            throw new IllegalArgumentException("displayNameKey must not be blank");
        }
        fallbackName = Objects.requireNonNullElse(fallbackName, "");
        if (resourceNamespace == null || !NAMESPACE.matcher(resourceNamespace).matches()) {
            throw new IllegalArgumentException("Invalid resourceNamespace: " + resourceNamespace);
        }
    }
}
