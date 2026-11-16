package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.core.MutableFloat;
import com.merlinkitsune.starengine.api.event.core.MutableInt;
import com.merlinkitsune.starengine.api.event.core.MutableValue;
import com.merlinkitsune.starengine.api.event.v1.entity.player.AnvilEvents;
import com.merlinkitsune.starengine.event.EventPoster;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 铁砧事件（镜像 Puzzles 21.1.66 {@code AnvilMenuFabricMixin}）。
 *
 * <p>Puzzles 用 MixinExtras {@code @Share LocalRef<MutableFloat>} 在 {@code onTake} 的两个注入点之间共享
 * {@code breakChance}；本实现改用 {@code @Unique} 字段，避免编译期依赖 MixinExtras，语义等价
 * （{@code onTake} 单次调用内字段只写一次、只读一次）。
 */
@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin extends ItemCombinerMenu {

    /**
     * 继承 {@link ItemCombinerMenu} 只为拿到它声明在父类上的 {@code access} / {@code player} /
     * {@code inputSlots} / {@code resultSlots} 四个 protected 字段。Mixin 的 {@code @Shadow} 只解析
     * 目标类<b>自身</b>声明的成员，父类成员会抛
     * {@code @Shadow field inputSlots was not located in net.minecraft.world.inventory.AnvilMenu}，
     * 所以这四个字段必须走继承而不是 shadow（与 Puzzles 21.1.66 的写法一致）。
     */
    protected AnvilMenuMixin(MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access) {
        super(type, id, inventory, access);
    }

    @Shadow
    @Final
    private DataSlot cost;

    @Shadow
    private String itemName;

    @Shadow
    public int repairItemCountCost;

    @Unique
    private MutableFloat starengine$breakChance;

    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
    private void starengine$onCreateResult(CallbackInfo callback) {
        ItemStack leftInput = this.inputSlots.getItem(0);
        if (leftInput.isEmpty()) {
            return;
        }
        ItemStack rightInput = this.inputSlots.getItem(1);
        MutableValue<ItemStack> output = MutableValue.fromValue(ItemStack.EMPTY);
        MutableInt enchantmentCost = MutableInt.fromValue(
                leftInput.getOrDefault(DataComponents.REPAIR_COST, 0) + rightInput.getOrDefault(DataComponents.REPAIR_COST, 0));
        MutableInt materialCost = MutableInt.fromValue(0);
        EventResult result = EventPoster.post(AnvilEvents.UPDATE,
                listener -> listener.onAnvilUpdate(leftInput, rightInput, output, this.itemName, enchantmentCost,
                        materialCost, this.player),
                EventResult.PASS);
        if (result.isPass()) {
            return;
        }
        callback.cancel();
        if (!result.getAsBoolean()) {
            return;
        }
        this.resultSlots.setItem(0, output.get());
        this.cost.set(enchantmentCost.getAsInt());
        this.repairItemCountCost = materialCost.getAsInt();
    }

    @Inject(method = "onTake",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/Container;setItem(ILnet/minecraft/world/item/ItemStack;)V"),
            slice = @Slice(to = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getCount()I")))
    private void starengine$onTakeFireAnvilUse(Player player, ItemStack itemStack, CallbackInfo callback) {
        if (!player.level().isClientSide) {
            this.starengine$breakChance = MutableFloat.fromValue(0.12F);
            AnvilEvents.USE.post(listener -> listener.onAnvilUse(player, this.inputSlots.getItem(0),
                    this.inputSlots.getItem(1), itemStack, this.starengine$breakChance));
        }
    }

    @Inject(method = "onTake",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/DataSlot;set(I)V", shift = At.Shift.AFTER),
            cancellable = true)
    private void starengine$onTakeApplyAnvilUse(Player player, ItemStack itemStack, CallbackInfo callback) {
        MutableFloat breakChance = this.starengine$breakChance;
        float chance = breakChance != null ? breakChance.getAsFloat() : 0.12F;
        this.access.execute((level, blockPos) -> {
            BlockState blockState = level.getBlockState(blockPos);
            if (!player.getAbilities().instabuild && blockState.is(BlockTags.ANVIL)
                    && player.getRandom().nextFloat() < chance) {
                BlockState damagedState = AnvilBlock.damage(blockState);
                if (damagedState == null) {
                    level.removeBlock(blockPos, false);
                    level.levelEvent(1029, blockPos, 0);
                } else {
                    level.setBlock(blockPos, damagedState, 2);
                    level.levelEvent(1030, blockPos, 0);
                }
            } else {
                level.levelEvent(1030, blockPos, 0);
            }
        });
        callback.cancel();
    }
}
