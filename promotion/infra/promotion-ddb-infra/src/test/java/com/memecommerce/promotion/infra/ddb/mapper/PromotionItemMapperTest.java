package com.memecommerce.promotion.infra.ddb.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

class PromotionItemMapperTest {

  @Test
  void bothImageRefsSurviveStorageAndDomainCopies() {
    var now = java.time.Instant.parse("2026-10-26T00:00:00Z");
    var desktop = com.memecommerce.promotion.domain.entity.PromotionImageRef.of(
        "desktop-file", "public", "desktop.png", "image/png", 100L, true,
        com.memecommerce.promotion.domain.entity.PromotionImageRefStatus.PENDING, null, now, now);
    var mobile = com.memecommerce.promotion.domain.entity.PromotionImageRef.of(
        "mobile-file", "public", "mobile.webp", "image/webp", 50L, false,
        com.memecommerce.promotion.domain.entity.PromotionImageRefStatus.PENDING, null, now, now);
    var promotion = Promotion.builder().id("pair").imageRef(desktop).mobileImageRef(mobile).build();
    var restored = PromotionItemMapper.toDomain(PromotionItemMapper.toItem(promotion));
    assertEquals("desktop-file", restored.getImageRef().getFileId());
    assertEquals("mobile-file", restored.getMobileImageRef().getFileId());
    assertEquals("mobile.webp", restored.getMobileImageRef().getKey());
    assertEquals(50L, restored.getMobileImageRef().getSize());
    assertEquals("mobile.webp", restored.withTimeSaleDetails(restored.getTimeSaleDetails())
        .getMobileImageRef().getKey());
    org.junit.jupiter.api.Assertions.assertNull(PromotionItemMapper.toDomain(
        PromotionItemMapper.toItem(Promotion.builder().imageRef(desktop).build())).getMobileImageRef());
  }

  @Test
  void preservesTimeSaleAllocationAndApprovedUnitPrice() {
    var details = new com.memecommerce.promotion.domain.entity.TimeSaleDetails(
        java.util.List.of(new com.memecommerce.promotion.domain.entity.TimeSaleStockAllocation("BLACK", "M", 25L)), "12900");
    var promotion = Promotion.builder().id("time-sale-1").targetType(PromotionTargetType.PRODUCT)
        .targetId("product-1").type(com.memecommerce.promotion.domain.entity.PromotionType.TIME_SALE)
        .timeSaleDetails(details).build();
    var restored = PromotionItemMapper.toDomain(PromotionItemMapper.toItem(promotion));
    assertEquals("12900", restored.getTimeSaleDetails().getUnitPrice());
    assertEquals(25L, restored.getTimeSaleDetails().getStockAllocations().get(0).getQuantity());
    assertEquals(details.getStockAllocations().get(0).inventoryId("product-1"),
        restored.getTimeSaleDetails().getStockAllocations().get(0).inventoryId("product-1"));
  }

  @Test
  void storesAndRestoresTargetName() {
    Promotion promotion = Promotion.builder()
        .id("promotion-1")
        .targetType(PromotionTargetType.EMOJI)
        .targetId("emoji-1")
        .targetName("웃는 고양이 이모지")
        .build();

    Map<String, AttributeValue> item = PromotionItemMapper.toItem(promotion);
    Promotion restored = PromotionItemMapper.toDomain(item);

    assertEquals("웃는 고양이 이모지", item.get(PromotionDdbSchema.FIELD_TARGET_NAME).s());
    assertEquals("웃는 고양이 이모지", restored.getTargetName());
  }
}
