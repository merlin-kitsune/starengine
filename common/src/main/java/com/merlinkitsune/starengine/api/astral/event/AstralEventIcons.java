package com.merlinkitsune.starengine.api.astral.event;

/**
 * Pure-string icon texture path normalizer shared by event registry validation and client overlays.
 *
 * <p>Rules:
 * <ul>
 *   <li>{@code "ns:foo"} -&gt; {@code "ns:textures/gui/event/foo.png"}</li>
 *   <li>{@code "foo"} with {@code defaultNamespace="ns"} -&gt; {@code "ns:textures/gui/event/foo.png"}</li>
 *   <li>{@code "ns:textures/gui/event/foo.png"} or {@code "ns:textures/custom/bar.png"} -&gt; kept as-is</li>
 *   <li>Optional tier suffix (from {@link AstralEventTier} or explicit string) is inserted before {@code ".png"}
 *       with a leading {@code '_'} separator if not already present.</li>
 * </ul>
 */
public final class AstralEventIcons {

    private static final String DEFAULT_PREFIX = "textures/gui/event/";
    private static final String TEXTURES_PREFIX = "textures/";
    private static final String PNG_SUFFIX = ".png";

    private AstralEventIcons() {
    }

    /** Normalizes an event icon reference without a tier suffix. */
    public static String normalizeTexturePath(String defaultNamespace, String rawIcon) {
        return normalizeTexturePath(defaultNamespace, rawIcon, 0);
    }

    /**
     * Normalizes an event icon reference, inserting the {@link AstralEventTier} suffix before {@code ".png"}
     * when {@code tier > 0}.
     */
    public static String normalizeTexturePath(String defaultNamespace, String rawIcon, int tier) {
        String suffix = tier > 0 ? AstralEventTier.of(tier).iconSuffix() : "";
        return normalizeTexturePath(defaultNamespace, rawIcon, suffix);
    }

    /**
     * Normalizes an event icon reference, inserting an explicit {@code tierSuffix} before {@code ".png"}
     * when non-null and non-blank.
     */
    public static String normalizeTexturePath(String defaultNamespace, String rawIcon, String tierSuffix) {
        if (rawIcon == null || rawIcon.isBlank()) {
            throw new IllegalArgumentException("rawIcon must not be blank");
        }
        String trimmed = rawIcon.trim();
        int colon = trimmed.indexOf(':');
        String ns;
        String path;
        if (colon >= 0) {
            ns = trimmed.substring(0, colon).trim();
            path = trimmed.substring(colon + 1).trim();
        } else {
            if (defaultNamespace == null || defaultNamespace.isBlank()) {
                throw new IllegalArgumentException("defaultNamespace must not be blank when rawIcon omits namespace: " + rawIcon);
            }
            ns = defaultNamespace.trim();
            path = trimmed;
        }
        if (ns.isEmpty() || path.isEmpty()) {
            throw new IllegalArgumentException("Invalid event icon reference: " + rawIcon);
        }
        if (path.indexOf(':') >= 0) {
            throw new IllegalArgumentException("Multiple ':' separators in event icon reference: " + rawIcon);
        }
        String texPath = path.startsWith(TEXTURES_PREFIX) ? path : DEFAULT_PREFIX + path;
        String stem = texPath.endsWith(PNG_SUFFIX)
                ? texPath.substring(0, texPath.length() - PNG_SUFFIX.length())
                : texPath;
        if (tierSuffix != null && !tierSuffix.isBlank()) {
            String clean = tierSuffix.trim();
            stem = clean.startsWith("_") ? stem + clean : stem + "_" + clean;
        }
        return ns + ":" + stem + PNG_SUFFIX;
    }
}
