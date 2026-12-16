package com.memecommerce.promotion.infra.schedule.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionImageRef;
import com.memecommerce.promotion.domain.entity.PromotionImageRefStatus;
import com.memecommerce.promotion.port.schedule.service.PromotionBannerManifestServiceV1;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

public final class S3PromotionBannerManifestServiceV1 implements PromotionBannerManifestServiceV1 {

  private static final String MANIFEST_KEY = "promotion/main-banner-promotion.json";
  private static final String CACHE_CONTROL = "public, max-age=60, s-maxage=60";

  private final S3Client s3Client;
  private final String publicBucket;

  public S3PromotionBannerManifestServiceV1(S3Client s3Client, String publicBucket) {
    this.s3Client = Objects.requireNonNull(s3Client, "s3Client");
    this.publicBucket = requireNonBlank("publicBucket", publicBucket);
  }

  @Override
  public void publish(List<Promotion> promotions, Instant generatedAt) {
    List<Promotion> displayablePromotions = promotions.stream()
        .filter(this::hasApprovedImage)
        .limit(7)
        .toList();
    byte[] payload = toJson(displayablePromotions, generatedAt).getBytes(StandardCharsets.UTF_8);

    s3Client.putObject(
        PutObjectRequest.builder()
            .bucket(publicBucket)
            .key(MANIFEST_KEY)
            .contentType("application/json; charset=utf-8")
            .cacheControl(CACHE_CONTROL)
            .build(),
        RequestBody.fromBytes(payload));
  }

  private boolean hasApprovedImage(Promotion promotion) {
    PromotionImageRef imageRef = promotion.getImageRef();
    return imageRef != null
        && imageRef.getStatus() == PromotionImageRefStatus.APPROVED
        && imageRef.getKey() != null
        && !imageRef.getKey().isBlank();
  }

  private String toJson(List<Promotion> promotions, Instant generatedAt) {
    String promotionItems = IntStream.range(0, promotions.size())
        .mapToObj(index -> toJsonItem(promotions.get(index), index + 4))
        .collect(Collectors.joining(","));
    return "{\"generatedAt\":\"" + generatedAt + "\",\"promotions\":[" + promotionItems + "]}";
  }

  private String toJsonItem(Promotion promotion, int sequence) {
    PromotionImageRef imageRef = promotion.getImageRef();
    return "{\"id\":\"" + escape(promotion.getId())
        + "\",\"status\":\"" + escape(promotion.getStatus().getCode())
        + "\",\"imageKey\":\"" + escape(imageRef.getKey())
        + "\",\"mobileImageKey\":\"" + escape(promotion.getMobileImageRef() == null
            ? imageRef.getKey() : promotion.getMobileImageRef().getKey())
        + "\",\"title\":\"" + escape(promotion.getTitle())
        + "\",\"description\":\"" + escape(promotion.getDescription())
        + "\",\"startAt\":\"" + promotion.getStartAt()
        + "\",\"endAt\":\"" + promotion.getEndAt()
        + "\",\"sequence\":" + sequence + "}";
  }

  private static String escape(String value) {
    if (value == null) return "";
    return value.replace("\\", "\\\\").replace("\"", "\\\"")
        .replace("\n", "\\n").replace("\r", "\\r");
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) throw new IllegalArgumentException(fieldName + "은 필수입니다.");
    return value;
  }
}
