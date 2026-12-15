package dev.sandbox.qol.event;

/** Client tick lifecycle. Instances are shared singletons since they carry no data. */
public abstract class TickEvent extends Event {
    public static final class Pre extends TickEvent {
        public static final Pre INSTANCE = new Pre();

        private Pre() {
        }
    }

    public static final class Post extends TickEvent {
        public static final Post INSTANCE = new Post();

        private Post() {
        }
    }
}
