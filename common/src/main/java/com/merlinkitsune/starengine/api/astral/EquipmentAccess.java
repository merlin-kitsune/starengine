package com.merlinkitsune.starengine.api.astral;

import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Merged non-player equipment. All reads use the current level thread, all writes the server thread.
 * Stacks are borrowed live references for identity-sensitive APIs. Never retain, copy back or mutate
 * through a view. A provider exposes its own physical inventory only, never the merged view.
 * @since 2.0.0-pre.3
 */
public interface EquipmentAccess {
    String CURIOS = "curios";
    enum Kind { DICE, SIGN, CHIP, OTHER }
    enum Reason {
        OK, INACTIVE, DUPLICATE, LOCKED, NO_DICE, CAPACITY, SCHOOL_LIMIT,
        WRONG_SLOT, STALE, INVALID, REJECTED
    }

    /** External sources have one untyped inventory. Curios addresses use dice, stand or chip. */
    record Slot(String source, String group, int index) {
        public Slot {
            if (source.isBlank() || group.isBlank() || index < 0) throw new IllegalArgumentException("Invalid slot");
        }
        public static Slot external(String id, int index) { return new Slot(id, "equipment", index); }
        public static Slot curio(String group, int index) { return new Slot(CURIOS, group, index); }
        public boolean external() { return !CURIOS.equals(source); }
    }

    interface Source {
        /** Pure type/ownership check. Must not call the equipment API or dispatch capabilities. */
        boolean supports(LivingEntity holder);
        int size(LivingEntity holder);
        ItemStack stack(LivingEntity holder, int index);
        default boolean enabled(LivingEntity holder, int index) { return true; }
    }

    /** Inactive or excess equipment remains visible for removal. */
    record Entry(Slot slot, Kind kind, ItemStack stack, Reason reason) {
        public boolean active() { return reason == Reason.OK; }
    }

    record Loadout(List<Entry> entries, int chipCapacity) {
        public Loadout { entries = List.copyOf(entries); }
        public ItemStack dice() { return first(Kind.DICE, false); }
        /** The equipped sign remains in place when dice are removed. */
        public ItemStack sign() { return first(Kind.SIGN, true); }
        public ItemStack activeSign() { return first(Kind.SIGN, false); }
        private ItemStack first(Kind kind, boolean includeSuspended) {
            for (Entry e : entries) {
                if (e.kind() == kind && (e.active() || includeSuspended && e.reason() == Reason.NO_DICE))
                    return e.stack();
            }
            return ItemStack.EMPTY;
        }
        public boolean active(ItemStack stack) {
            for (Entry e : entries) if (e.stack() == stack && e.active()) return true;
            return false;
        }
        public List<ItemStack> chips() {
            return entries.stream().filter(e -> e.kind() == Kind.CHIP && e.active()).map(Entry::stack).toList();
        }
    }

    /** Expected must be the current original reference. Use EMPTY for empty slots or removals. */
    record Edit(Slot slot, ItemStack expected, ItemStack incoming) {
        public Edit {
            Objects.requireNonNull(slot);
            Objects.requireNonNull(expected);
            Objects.requireNonNull(incoming);
        }
    }
    record Change(LivingEntity holder, Loadout before, Loadout after) {}

    Kind classify(ItemStack stack);
    List<Item> equipmentItems();
    /** Stable namespaced id. Registration returns an idempotent removal handle. */
    Runnable registerSource(String id, Source source);
    /**
     * Opt non-player companions into managed Curios slots, excluding external slots for this type.
     * The returned handle withdraws this registration only. Register during setup, on both sides.
     * @since 2.0.0-pre.6
     */
    default Runnable registerCuriosOnly(Class<? extends LivingEntity> type) {
        throw new UnsupportedOperationException("Curios-only companions require Astral Dice 2.0.0-pre.12");
    }
    boolean hasExternalSource(LivingEntity holder);
    Loadout loadout(LivingEntity holder);

    /** Evaluate the final state of a move, replacement or swap without publishing or writing. */
    Reason previewChange(LivingEntity holder, List<Edit> edits);
    /**
     * Revalidate all expectations, restrictions and capacity immediately before a synchronous,
     * caller-owned atomic write. The inventory owner is responsible for conservation, rollback
     * and synchronization. Return false only when no change remains. No implicit inventory writes.
     */
    Reason commitChange(LivingEntity holder, List<Edit> edits, BooleanSupplier atomicWrite);
    /** Notify after native updates. The host also reconciles on tick for reloads and permission changes. */
    void changed(LivingEntity holder);
    Runnable observe(Consumer<Change> listener);
}
