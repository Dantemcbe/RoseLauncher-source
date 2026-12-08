package org.cloudburstmc.protocol.common.util;

import java.util.Objects;
import java.util.function.BiConsumer;

@FunctionalInterface
public interface TriConsumer<T, U, R> {









    void accept(T t, U u, R r);













    default TriConsumer<T, U, R> andThen(TriConsumer<? super T, ? super U, ? super R> after) {
        Objects.requireNonNull(after);

        return (l, m, r) -> {
            accept(l, m, r);
            after.accept(l, m, r);
        };
    }

    static <T, U, R> TriConsumer<T, U, R> from(BiConsumer<? super T, ? super R> consumer) {
        Objects.requireNonNull(consumer);
        return (l, m, r) -> consumer.accept(l, r);
    }
}
