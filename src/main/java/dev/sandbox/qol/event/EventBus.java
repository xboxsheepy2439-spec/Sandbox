package dev.sandbox.qol.event;

import org.slf4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Reflection-free publish/subscribe bus. Listeners are plain lambdas registered against an exact
 * event class, ordered by priority (highest first). A throwing listener is logged and isolated so
 * it cannot break other listeners or the game loop.
 */
public final class EventBus {
    private record Listener(int priority, Consumer<Event> handler) {
    }

    private final Map<Class<? extends Event>, CopyOnWriteArrayList<Listener>> listeners = new ConcurrentHashMap<>();
    private final Logger logger;

    public EventBus(Logger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public <T extends Event> Subscription subscribe(Class<T> type, Consumer<? super T> handler) {
        return subscribe(type, Priority.NORMAL, handler);
    }

    @SuppressWarnings("unchecked")
    public <T extends Event> Subscription subscribe(Class<T> type, int priority, Consumer<? super T> handler) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(handler, "handler");

        Listener listener = new Listener(priority, event -> handler.accept((T) event));
        CopyOnWriteArrayList<Listener> list = listeners.computeIfAbsent(type, key -> new CopyOnWriteArrayList<>());
        synchronized (list) {
            list.add(listener);
            list.sort((a, b) -> Integer.compare(b.priority(), a.priority()));
        }
        return () -> list.remove(listener);
    }

    public <T extends Event> T post(T event) {
        List<Listener> list = listeners.get(event.getClass());
        if (list == null || list.isEmpty()) {
            return event;
        }
        for (Listener listener : list) {
            try {
                listener.handler().accept(event);
            } catch (Throwable t) {
                logger.error("Listener failed while handling {}", event.getClass().getSimpleName(), t);
            }
        }
        return event;
    }

    public boolean hasListeners(Class<? extends Event> type) {
        List<Listener> list = listeners.get(type);
        return list != null && !list.isEmpty();
    }
}
