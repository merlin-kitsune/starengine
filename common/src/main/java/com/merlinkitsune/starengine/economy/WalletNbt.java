package com.merlinkitsune.starengine.economy;

import java.util.OptionalLong;
import java.util.function.ToLongFunction;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.Tag;

/** An absent wallet starts at zero. An existing malformed one must survive a failed credit. */
final class WalletNbt {
    private WalletNbt() {}

    static OptionalLong read(CompoundTag persistent, String namespace, String walletKey,
                             String balanceKey, ToLongFunction<CompoundTag> readAmount) {
        Tag root = persistent.get(namespace);
        if (root == null) return OptionalLong.of(0);
        if (!(root instanceof CompoundTag mod)) return OptionalLong.empty();
        Tag account = mod.get(walletKey);
        if (account == null) return OptionalLong.of(0);
        if (!(account instanceof CompoundTag wallet)) return OptionalLong.empty();
        Tag raw = wallet.get(balanceKey);
        if (raw == null) return OptionalLong.of(0);
        if (!(raw instanceof LongTag || raw instanceof IntTag || raw instanceof ShortTag || raw instanceof ByteTag))
            return OptionalLong.empty();
        long value = readAmount.applyAsLong(wallet);
        return value < 0 ? OptionalLong.empty() : OptionalLong.of(value);
    }
}
