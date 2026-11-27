package com.backhaulconnect.shared.application;

import java.util.function.Supplier;

/** A short serialized domain transaction. Callbacks must not perform external I/O. */
public interface DomainWrites {
    <T> T execute(Supplier<T> mutation);
}
