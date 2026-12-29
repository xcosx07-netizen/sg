package com.srtking11.jujutsu;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class Net {
    public static final int DOMAIN = 0, REVERT = 1, SKIN = 2;

    public record Action(int id) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(Jujutsu.id("action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Action::id, Action::new);
        @Override public Type<Action> type() { return TYPE; }
    }

    public record Look(UUID player, int look) implements CustomPacketPayload {
        public static final Type<Look> TYPE = new Type<>(Jujutsu.id("look"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Look> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Look::player, ByteBufCodecs.VAR_INT, Look::look, Look::new);
        @Override public Type<Look> type() { return TYPE; }
    }
}
