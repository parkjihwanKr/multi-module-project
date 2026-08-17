package com.memecommerce.emoji.app;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

final class EmojiCatalogPayloadJson {
  private EmojiCatalogPayloadJson() {}

  public static String of(
      String id, String name, String description, BigDecimal price, List<String> certificates,
      boolean certVisibility, String ownerSub, String ownerNickname, String thumbnailImageKey,
      List<String> imageKeyList,
      List<CatalogTag> tags, boolean searchable, Long searchBoostScore,
      EmojiPackStatus status, Instant createdAt, Instant saleStartAt, Instant saleEndAt) {
    return "{" + field("id", id) + "," + field("name", name) + ","
        + field("description", description) + "," + field("price", price.toPlainString()) + ","
        + field("category", "DIGITAL") + "," + field("color", null) + ","
        + field("size", null) + "," + array("certificatesToString", certificates) + ","
        + "\"certVisibility\":" + certVisibility + "," + field("ownerSub", ownerSub) + ","
        + field("ownerNickname", ownerNickname) + "," + field("thumbnailImageKey", thumbnailImageKey) + ","
        + array("imageKeyList", imageKeyList) + ","
        + array("tags", tags.stream().map(CatalogTag::getCode).toList()) + ","
        + "\"searchable\":" + searchable + "," + "\"searchBoostScore\":" + searchBoostScore + ","
        + field("status", status.getCode()) + "," + field("createdAt", UseCaseSupport.isoInstant(createdAt)) + ","
        + field("saleStartAt", UseCaseSupport.isoInstant(saleStartAt)) + ","
        + field("saleEndAt", UseCaseSupport.isoInstant(saleEndAt)) + "}";
  }

  private static String field(String name, String value) { return "\"" + name + "\":" + value(value); }
  private static String array(String name, List<String> values) {
    if (values == null) return "\"" + name + "\":null";
    return "\"" + name + "\":[" + values.stream().map(EmojiCatalogPayloadJson::value)
        .collect(Collectors.joining(",")) + "]";
  }
  private static String value(String value) {
    return value == null ? "null" : "\"" + value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"") + "\"";
  }
}
