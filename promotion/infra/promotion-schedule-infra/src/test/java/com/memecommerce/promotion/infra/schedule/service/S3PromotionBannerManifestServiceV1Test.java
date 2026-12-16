package com.memecommerce.promotion.infra.schedule.service;

import static org.junit.jupiter.api.Assertions.*;
import com.memecommerce.promotion.domain.entity.*;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

class S3PromotionBannerManifestServiceV1Test {
  @Test
  void publishesBothImageKeysAndFallsBackForLegacyBanners() {
    AtomicReference<String> json = new AtomicReference<>();
    var s3 = (S3Client) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {S3Client.class},
        (proxy, method, args) -> {
          if (!method.getName().equals("putObject")) throw new AssertionError(method.getName());
          assertEquals("promotion/main-banner-promotion.json", ((PutObjectRequest) args[0]).key());
          assertEquals("public", ((PutObjectRequest) args[0]).bucket());
          try (var stream = ((RequestBody) args[1]).contentStreamProvider().newStream()) {
            json.set(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
          }
          return PutObjectResponse.builder().build();
        });
    var now = Instant.parse("2026-10-26T00:00:00Z");
    var desktop = PromotionImageRef.of("desktop", "public", "desktop.png", "image/png", 100L,
        true, PromotionImageRefStatus.APPROVED, null, now, now);
    var mobile = PromotionImageRef.of("mobile", "public", "mobile.png", "image/png", 50L,
        false, PromotionImageRefStatus.APPROVED, null, now, now);
    var pair = Promotion.builder().id("pair").type(PromotionType.TIME_SALE).status(PromotionStatus.ACTIVE)
        .imageRef(desktop).mobileImageRef(mobile).startAt(now).endAt(now.plusSeconds(3600)).build();
    var legacy = Promotion.builder().id("legacy").type(PromotionType.MAIN_BANNER).status(PromotionStatus.ACTIVE)
        .imageRef(desktop).startAt(now).endAt(now.plusSeconds(3600)).build();
    new S3PromotionBannerManifestServiceV1(s3, "public").publish(List.of(pair, legacy), now);
    assertTrue(json.get().contains("\"imageKey\":\"desktop.png\",\"mobileImageKey\":\"mobile.png\""));
    assertTrue(json.get().contains("\"mobileImageKey\":\"desktop.png\""));
  }
}
