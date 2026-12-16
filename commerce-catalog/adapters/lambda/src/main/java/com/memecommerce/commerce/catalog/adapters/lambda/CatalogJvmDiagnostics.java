package com.memecommerce.commerce.catalog.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import java.lang.management.CompilationMXBean;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.List;
import java.util.function.ToLongFunction;

final class CatalogJvmDiagnostics {
  private static final boolean ENABLED =
      Boolean.parseBoolean(System.getenv("CATALOG_JVM_DIAGNOSTICS"));

  private CatalogJvmDiagnostics() {}

  static Snapshot start(Context context) {
    if (!ENABLED || context == null) return null;
    try {
      return Snapshot.capture();
    } catch (RuntimeException exception) {
      warn(exception);
      return null;
    }
  }

  static void finish(Context context, Snapshot before) {
    if (before == null) return;
    try {
      Snapshot after = Snapshot.capture();
      context.getLogger().log(
          "catalog_jvm_diagnostics requestId=" + context.getAwsRequestId()
              + " jitCompilationMs=" + delta(before.compilationMs(), after.compilationMs())
              + " gcCollections=" + delta(before.gcCollections(), after.gcCollections())
              + " gcCollectionMs=" + delta(before.gcCollectionMs(), after.gcCollectionMs())
              + " threadsStarted=" + delta(before.threadsStarted(), after.threadsStarted())
              + " threadsLiveBefore=" + before.threadsLive()
              + " threadsLiveAfter=" + after.threadsLive() + "\n");
    } catch (RuntimeException exception) {
      warn(exception);
    }
  }

  private static long delta(long before, long after) {
    return before < 0 || after < before ? -1 : after - before;
  }

  private static void warn(RuntimeException exception) {
    System.getLogger(CatalogJvmDiagnostics.class.getName()).log(
        System.Logger.Level.WARNING, "Could not record catalog JVM diagnostics", exception);
  }

  record Snapshot(
      long compilationMs, long gcCollections, long gcCollectionMs, long threadsStarted,
      int threadsLive) {
    private static Snapshot capture() {
      CompilationMXBean compiler = ManagementFactory.getCompilationMXBean();
      long compilationMs = compiler != null && compiler.isCompilationTimeMonitoringSupported()
          ? compiler.getTotalCompilationTime() : -1;
      List<GarbageCollectorMXBean> collectors = ManagementFactory.getGarbageCollectorMXBeans();
      ThreadMXBean threads = ManagementFactory.getThreadMXBean();
      return new Snapshot(
          compilationMs,
          sumSupported(collectors, GarbageCollectorMXBean::getCollectionCount),
          sumSupported(collectors, GarbageCollectorMXBean::getCollectionTime),
          threads.getTotalStartedThreadCount(),
          threads.getThreadCount());
    }

    private static long sumSupported(
        List<GarbageCollectorMXBean> collectors, ToLongFunction<GarbageCollectorMXBean> metric) {
      return collectors.stream().mapToLong(metric).filter(value -> value >= 0)
          .reduce(Long::sum).orElse(-1);
    }
  }
}
