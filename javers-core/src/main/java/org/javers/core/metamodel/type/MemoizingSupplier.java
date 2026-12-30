package org.javers.core.metamodel.type;

import org.javers.common.validation.Validate;

import java.util.function.Supplier;

/**
 * Calls the delegate on the first {@link #get()} and remembers the result.
 * <br/>
 * In a race, the delegate can be called more than once,
 * so it should be cheap enough and return the same result every time.
 */
class MemoizingSupplier<T> implements Supplier<T> {
    private final Supplier<T> delegate;
    private volatile T value;

    MemoizingSupplier(Supplier<T> delegate) {
        Validate.argumentIsNotNull(delegate);
        this.delegate = delegate;
    }

    @Override
    public T get() {
        if (value == null) {
            value = delegate.get();
        }
        return value;
    }
}
