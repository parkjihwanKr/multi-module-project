package com.memecommerce.platform.wiring;

import java.util.function.Supplier;

public final class LazyWiring<T> {
  private final Class<?> assemblyLock;
  private volatile T instance;

  public LazyWiring(Class<?> assemblyLock) {
    this.assemblyLock = assemblyLock;
  }

  public T get(Supplier<? extends T> assemble) {
    // 1) 이미 초기화됐으면 바로 반환
    T current = instance;
    if (current != null) return current;

    // 2) 락을 얻은 뒤, 다시 확인
    synchronized (assemblyLock) {
      if (instance == null) instance = assemble.get();
      return instance;
    }
  }
}