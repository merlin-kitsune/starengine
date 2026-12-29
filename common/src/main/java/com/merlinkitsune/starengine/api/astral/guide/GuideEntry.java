package com.merlinkitsune.starengine.api.astral.guide;

import java.util.regex.Pattern;

/**
 * Declares an addon entry inserted into a category or chapter of Mimi's Design Guide.
 *
 * @param sourceId       registered {@link GuideSource#sourceId()} owning this entry
 * @param entryId        unique entry identifier within the guide
 * @param targetCategory built-in category or registered chapter ID receiving this entry
 * @param afterEntryId   optional entry ID after which to insert this entry (nullable; blank normalized to null)
 * @param order          relative ordering tie-breaker (ascending)
 * @param jsonBasePath   base resource path for this entry's localized JSON content
 * @param itemId         optional namespaced item ID ({@code "ns:path"}) for icon/linking (nullable)
 * @param gateType       optional unlock gate type (nullable; e.g. advancement, research, chip)
 * @param gateId         optional unlock gate identifier (nullable)
 */
public record GuideEntry(
        String sourceId,
        String entryId,
        String targetCategory,
        String afterEntryId,
        int order,
        String jsonBasePath,
        String itemId,
        String gateType,
        String gateId
) {
    private static final Pattern NAMESPACED_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    public GuideEntry {
        if (sourceId == null || sourceId.isBlank()) {
            throw new IllegalArgumentException("sourceId must not be blank");
        }
        if (entryId == null || entryId.isBlank()) {
            throw new IllegalArgumentException("entryId must not be blank");
        }
        if (targetCategory == null || targetCategory.isBlank()) {
            throw new IllegalArgumentException("targetCategory must not be blank");
        }
        if (afterEntryId != null && afterEntryId.isBlank()) {
            afterEntryId = null;
        }
        if (jsonBasePath == null || jsonBasePath.isBlank()) {
            throw new IllegalArgumentException("jsonBasePath must not be blank");
        }
        if (itemId != null && itemId.isBlank()) {
            itemId = null;
        }
        if (itemId != null && !NAMESPACED_ID.matcher(itemId).matches()) {
            throw new IllegalArgumentException("Expected namespaced itemId 'ns:path': " + itemId);
        }
        if (gateType != null && gateType.isBlank()) {
            gateType = null;
        }
        if (gateId != null && gateId.isBlank()) {
            gateId = null;
        }
    }
}
