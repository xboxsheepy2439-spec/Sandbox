package dev.sandbox.qol.event;

import net.minecraft.network.packet.Packet;

import java.util.Objects;

/** Packet lifecycle. {@link Send} is client-to-server, {@link Receive} is server-to-client. */
public abstract class PacketEvent extends CancellableEvent {
    private Packet<?> packet;

    protected PacketEvent(Packet<?> packet) {
        this.packet = Objects.requireNonNull(packet, "packet");
    }

    public Packet<?> getPacket() {
        return packet;
    }

    /** Replaces the packet that will be sent or processed. */
    public void setPacket(Packet<?> packet) {
        this.packet = Objects.requireNonNull(packet, "packet");
    }

    public static final class Send extends PacketEvent {
        public Send(Packet<?> packet) {
            super(packet);
        }
    }

    public static final class Receive extends PacketEvent {
        public Receive(Packet<?> packet) {
            super(packet);
        }
    }
}
