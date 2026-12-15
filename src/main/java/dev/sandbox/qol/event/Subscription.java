package dev.sandbox.qol.event;

/** Handle returned by {@link EventBus#subscribe}; call {@link #unsubscribe()} to detach the listener. */
@FunctionalInterface
public interface Subscription {
    void unsubscribe();
}
