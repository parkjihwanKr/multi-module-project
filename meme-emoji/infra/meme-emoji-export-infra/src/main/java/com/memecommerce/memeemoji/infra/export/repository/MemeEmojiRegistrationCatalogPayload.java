package com.memecommerce.memeemoji.infra.export.repository;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.LinkedHashMap;
import java.util.Map;

/** 결제 완료 트랜잭션에서 저장할 카탈로그 판매 조건 스냅샷. */
final class MemeEmojiRegistrationCatalogPayload {
  private MemeEmojiRegistrationCatalogPayload() {}

  static String serialize(MemeEmojiPack pack) {
    if (pack.getPrice() == null || pack.getSaleStartAt() == null || pack.getSaleEndAt() == null
        || !pack.getSaleEndAt().isAfter(pack.getSaleStartAt())) {
      throw new IllegalArgumentException("밈모지 판매 가격과 판매 기간이 필요합니다.");
    }
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("id", pack.getId());
    payload.put("name", pack.getName());
    payload.put("description", pack.getDescription());
    payload.put("price", pack.getPrice().toPlainString());
    payload.put("category", "DIGITAL");
    payload.put("ownerSub", pack.getOwnerSub());
    payload.put("ownerNickname", pack.getOwnerNickname());
    payload.put("thumbnailImageKey", pack.getMemeEmojiImageRefs().stream()
        .filter(MemeEmojiImageRef::isPrimary).map(MemeEmojiImageRef::getKey).findFirst().orElse(null));
    payload.put("imageKeyList", pack.getMemeEmojiImageRefs().stream().map(MemeEmojiImageRef::getKey).toList());
    payload.put("tags", pack.getTags().stream().map(tag -> tag.getCode()).toList());
    payload.put("searchable", true);
    payload.put("searchBoostScore", pack.getSearchBoostScore());
    payload.put("status", "PAYMENT_CONFIRMED");
    payload.put("createdAt", pack.getCreatedAt().toString());
    payload.put("saleStartAt", pack.getSaleStartAt().toString());
    payload.put("saleEndAt", pack.getSaleEndAt().toString());
    try {
      return JsonMapperFactory.defaultMapper().writeValueAsString(payload);
    } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
      throw new IllegalStateException("밈모지 결제 완료 카탈로그 직렬화에 실패했습니다.", exception);
    }
  }
}
