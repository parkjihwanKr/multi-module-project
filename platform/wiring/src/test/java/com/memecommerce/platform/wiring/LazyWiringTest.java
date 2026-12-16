package com.memecommerce.platform.wiring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class LazyWiringTest {
  @Test
  void retriesAfterAssemblyFailsAndKeepsTheSuccessfulInstance() {
    var assembly = new LazyWiring<>(LazyWiringTest.class);
    var expected = new Object();

    assertThrows(IllegalStateException.class, () -> assembly.get(() -> {
      throw new IllegalStateException("configuration unavailable");
    }));
    assertSame(expected, assembly.get(() -> expected));
    assertSame(expected, assembly.get(Object::new));
  }

  @Test
  void publishesOneSuccessfullyAssembledInstanceToConcurrentCallers() throws Exception {
    var assembly = new LazyWiring<>(LazyWiringTest.class);
    var callersReady = new CountDownLatch(2);
    var startAssembly = new CountDownLatch(1);
    var attempts = new AtomicInteger();
    Supplier<Object> factory = () -> {
      attempts.incrementAndGet();
      return new Object();
    };
    var executor = Executors.newFixedThreadPool(2);
    try {
      Callable<Object> task = () -> {
        callersReady.countDown();
        if (!startAssembly.await(5, TimeUnit.SECONDS)) {
          throw new IllegalStateException("concurrent callers did not start");
        }
        return assembly.get(factory);
      };
      var first = executor.submit(task);
      var second = executor.submit(task);
      if (!callersReady.await(5, TimeUnit.SECONDS)) {
        throw new IllegalStateException("concurrent callers are not ready");
      }
      startAssembly.countDown();
      assertSame(first.get(5, TimeUnit.SECONDS), second.get(5, TimeUnit.SECONDS));
      assertEquals(1, attempts.get());
    } finally {
      executor.shutdownNow();
    }
  }
}
