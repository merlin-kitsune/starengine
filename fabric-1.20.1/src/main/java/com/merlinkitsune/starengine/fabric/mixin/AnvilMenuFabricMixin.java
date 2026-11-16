package com.merlinkitsune.starengine.fabric.mixin;

import com.merlinkitsune.starengine.api.event.core.EventResult;
import com.merlinkitsune.starengine.api.event.core.MutableFloat;
import com.merlinkitsune.starengine.api.event.core.MutableInt;
import com.merlinkitsune.starengine.api.event.core.MutableValue;
import com.merlinkitsune.starengine.api.event.v1.entity.player.AnvilRepairCallback;
import com.merlinkitsune.starengine.api.event.v1.entity.player.AnvilUpdateCallback;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 铁砧两件事：结果重算（{@code AnvilUpdateCallback}）与取走成品（{@code AnvilRepairCallback}）。
 *
 * <p>注入点逐条复刻 Puzzles 1.20.1：
 * <ul>
 *   <li>{@code createResult} HEAD（可取消）—— 结果重算；</li>
 *   <li>{@code onTake} 的 {@code Container#setItem}（{@code @Slice} 到 {@code ItemStack#getCount} 为止，
 *       <b>不可取消</b>）—— 派发修复事件，此时输入槽还没被消耗；</li>
 *   <li>{@code onTake} 的 {@code DataSlot#set} 之后（可取消）—— 用 {@code breakChance} 的**终值**
 *       自行处理铁砧损坏，并取消原版尾段。</li>
 * </ul>
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuFabricMixin extends ItemCombinerMenu {

    /**
     * 构造器只是为了满足 javac 对 super() 的要求；mixin 类不会被实例化。
     * 形参匹配 {@link ItemCombinerMenu} 的构造器。
     *
     * <p>{@code access/player/inputSlots/resultSlots} 声明在 {@code ItemCombinerMenu}
     * 而不是 {@code AnvilMenu}；MixIn 不允许对继承字段写
     * {@code @Shadow}（会抛 {@code @Shadow field ... was not located in AnvilMenu}），
     * 所以本类直接继承 {@code ItemCombinerMenu}，用真的继承字段。
     */
    protected AnvilMenuFabricMixin(MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access) {
        super(type, id, inventory, access);
    }
    @Shadow
    private DataSlot cost;
    @Shadow
    private String itemName;
    @Shadow
    private int repairItemCountCost;

    /** 修复回调写入的损坏概率；{@code onTake} 前半段装初值、后半段取终值。 */
    @Unique
    private MutableFloat starengine$breakChance;

    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
    private void starengine$onCreateResult(CallbackInfo callback) {
        ItemStack left = this.inputSlots.getItem(0);
        if (left.isEmpty()) {
            return;
        }
        ItemStack right = this.inputSlots.getItem(1);
        MutableValue<ItemStack> output = MutableValue.fromValue(ItemStack.EMPTY);
        MutableInt xpCost = MutableInt.fromValue(left.getBaseRepairCost() + right.getBaseRepairCost());
        MutableInt materialCost = MutableInt.fromValue(0);
        EventResult result = AnvilUpdateCallback.fire(left, right, output, this.itemName, xpCost, materialCost, this.player);
        if (result.isPass()) {
            // 不干预：原版继续算
            return;
        }
        callback.cancel();
        if (!result.getAsBoolean()) {
            // 取消且不给产出
            return;
        }
        this.resultSlots.setItem(0, output.get());
        this.cost.set(xpCost.getAsInt());
        this.repairItemCountCost = materialCost.getAsInt();
    }

    @Inject(
            method = "onTake",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/Container;setItem(ILnet/minecraft/world/item/ItemStack;)V"
            ),
            slice = @Slice(to = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getCount()I"))
    )
    private void starengine$onTakeRepair(Player player, ItemStack itemStack, CallbackInfo callback) {
        this.starengine$breakChance = MutableFloat.fromValue(0.12f);
        AnvilRepairCallback.fire(player, this.inputSlots.getItem(0), this.inputSlots.getItem(1), itemStack,
                this.starengine$breakChance);
    }

    @Inject(
            method = "onTake",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/inventory/DataSlot;set(I)V",
                    shift = At.Shift.AFTER
            ),
            cancellable = true
    )
    private void starengine$onTakeDamageAnvil(Player player, ItemStack itemStack, CallbackInfo callback) {
        MutableFloat breakChance = Objects.requireNonNull(this.starengine$breakChance, "break chance is null");
        this.starengine$breakChance = null;
        float chance = breakChance.getAsFloat();
        this.access.execute((Level level, BlockPos pos) -> {
            BlockState state = level.getBlockState(pos);
            if (!player.getAbilities().instabuild && state.is(BlockTags.ANVIL)
                    && player.getRandom().nextFloat() < chance) {
                BlockState damaged = AnvilBlock.damage(state);
                if (damaged == null) {
                    level.removeBlock(pos, false);
                    level.levelEvent(1029, pos, 0);
                } else {
                    level.setBlock(pos, damaged, 2);
                    level.levelEvent(1030, pos, 0);
                }
            }
        });
        callback.cancel();
    }
}
