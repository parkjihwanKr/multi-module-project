package com.memecommerce.common.api.factory;

import com.memecommerce.common.api.service.PresignServiceImplV1;
import com.memecommerce.common.api.service.PresignServiceV1;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.util.Map;
import java.util.Objects;

public final class PresignServiceFactory {
  private PresignServiceFactory() {}

  // Lazy singletons
  private static volatile PresignServiceV1 SINGLETON;
  private static volatile S3Presigner CACHED_PRESIGNER;

  public static PresignServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (PresignServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build(configFromEnv());
        }
      }
    }
    return SINGLETON;
  }

  public static PresignServiceV1 build(Config cfg) {
    validate(cfg);
    if (CACHED_PRESIGNER == null) {
      synchronized (PresignServiceFactory.class) {
        if (CACHED_PRESIGNER == null) {
          CACHED_PRESIGNER = S3Presigner.builder().build();
        }
      }
    }

    // 확장성을 위해 kms 암호화 방식도 남겨둠.
    // PresignServiceImplV1 시그니처에 맞춰 전달 (예: (presigner, bucket, sse, kmsKeyArn))
    return new PresignServiceImplV1(
        CACHED_PRESIGNER,
        cfg.bucket(),
        cfg.sse(),
        cfg.kmsKeyArn()
    );
  }

  public static void resetForTests() {
    SINGLETON = null;
    if (CACHED_PRESIGNER != null) {
      try { CACHED_PRESIGNER.close(); } catch (Throwable ignore) {}
      CACHED_PRESIGNER = null;
    }
  }

  private static Config configFromEnv() {
    Map<String, String> env = System.getenv();
    String bucket = env.getOrDefault(
        "UPLOADS_BUCKET", "meme-commerce-bucket");
    String sse    = env.getOrDefault("SSE", "AES256");
    String kmsArn = env.getOrDefault("SSE_KMS_ARN", "");
    return new Config(bucket, sse, kmsArn);
  }

  private static void validate(Config c) {
    if (c == null || isBlank(c.bucket())) {
      throw new IllegalStateException("UPLOADS_BUCKET is required");
    }
    String sse = Objects.toString(c.sse(), "AES256");
    if (!"AES256".equalsIgnoreCase(sse) && !"aws:kms".equalsIgnoreCase(sse)) {
      throw new IllegalStateException("SSE must be AES256 or aws:kms");
    }
    if ("aws:kms".equalsIgnoreCase(sse) && isBlank(c.kmsKeyArn())) {
      throw new IllegalStateException("SSE=aws:kms requires SSE_KMS_ARN");
    }
  }

  private static boolean isBlank(String s) { return s == null || s.isBlank(); }

  public record Config(String bucket, String sse, String kmsKeyArn) {}
}
