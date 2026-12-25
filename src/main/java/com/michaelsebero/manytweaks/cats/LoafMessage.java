package com.michaelsebero.manytweaks.cats;

import com.michaelsebero.manytweaks.client.LoafPose;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class LoafMessage implements IMessage {

    private int entityId;
    private boolean loafing;

    public LoafMessage() { }

    LoafMessage(int entityId, boolean loafing) {
        this.entityId = entityId;
        this.loafing = loafing;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        entityId = buf.readInt();
        loafing = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeBoolean(loafing);
    }

    public static final class Handler implements IMessageHandler<LoafMessage, IMessage> {

        @Override
        public IMessage onMessage(LoafMessage message, MessageContext context) {
            LoafPose.receive(message.entityId, message.loafing);
            return null;
        }
    }
}
