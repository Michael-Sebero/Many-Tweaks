package com.michaelsebero.manytweaks.babies;

import com.michaelsebero.manytweaks.client.BabyAges;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Clients are normally only told whether a mob is a baby, not how old it is. */
public final class AgeMessage implements IMessage {

    private int entityId;
    private int age;
    private int childhood;

    public AgeMessage() { }

    AgeMessage(int entityId, int age, int childhood) {
        this.entityId = entityId;
        this.age = age;
        this.childhood = childhood;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        entityId = buf.readInt();
        age = buf.readInt();
        childhood = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(entityId);
        buf.writeInt(age);
        buf.writeInt(childhood);
    }

    public static final class Handler implements IMessageHandler<AgeMessage, IMessage> {

        @Override
        public IMessage onMessage(AgeMessage message, MessageContext context) {
            BabyAges.receive(message.entityId, message.age, message.childhood);
            return null;
        }
    }
}
