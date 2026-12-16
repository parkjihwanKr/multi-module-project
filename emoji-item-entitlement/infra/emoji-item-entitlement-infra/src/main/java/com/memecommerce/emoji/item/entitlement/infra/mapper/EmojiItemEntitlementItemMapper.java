package com.memecommerce.emoji.item.entitlement.infra.mapper;

import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlement;
import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlementStatus;
import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlementType;
import com.memecommerce.emoji.item.entitlement.infra.ddb.schema.EmojiItemEntitlementDdbSchema;
import java.time.Instant;
import java.util.Map;
import java.util.List;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class EmojiItemEntitlementItemMapper {
  private EmojiItemEntitlementItemMapper() {
  }

  public static EmojiItemEntitlement toDomain(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) {
      throw new IllegalArgumentException("item은 필수입니다.");
    }

    return EmojiItemEntitlement.builder()
        .id(readS(item, EmojiItemEntitlementDdbSchema.FIELD_ID))
        .userSub(readS(item, EmojiItemEntitlementDdbSchema.FIELD_USER_SUB))
        .itemType(EmojiItemEntitlementType.fromCode(
            readS(item, EmojiItemEntitlementDdbSchema.FIELD_ITEM_TYPE)))
        .itemId(readS(item, EmojiItemEntitlementDdbSchema.FIELD_ITEM_ID))
        .entitlementId(readS(item, EmojiItemEntitlementDdbSchema.FIELD_ENTITLEMENT_ID))
        .orderId(readS(item, EmojiItemEntitlementDdbSchema.FIELD_ORDER_ID))
        .paymentId(readS(item, EmojiItemEntitlementDdbSchema.FIELD_PAYMENT_ID))
        .status(EmojiItemEntitlementStatus.fromCode(
            readS(item, EmojiItemEntitlementDdbSchema.FIELD_STATUS)))
        .name(readS(item, EmojiItemEntitlementDdbSchema.FIELD_NAME))
        .description(readS(item, EmojiItemEntitlementDdbSchema.FIELD_DESCRIPTION))
        .primaryImageKey(readS(item, EmojiItemEntitlementDdbSchema.FIELD_PRIMARY_IMAGE_KEY))
        .emojiItemCoverImageKey(readS(item, EmojiItemEntitlementDdbSchema.FIELD_EMOJI_ITEM_COVER_IMAGE_KEY))
        .emojiItemImageKeyList(readStringList(item, EmojiItemEntitlementDdbSchema.FIELD_EMOJI_ITEM_IMAGE_KEY_LIST))
        .isDerivative(readBoolean(item, EmojiItemEntitlementDdbSchema.FIELD_IS_DERIVATIVE))
        .ownerSub(readS(item, EmojiItemEntitlementDdbSchema.FIELD_OWNER_SUB))
        .ownerNickname(readS(item, EmojiItemEntitlementDdbSchema.FIELD_OWNER_NICKNAME))
        .purchasedAt(readInstant(item, EmojiItemEntitlementDdbSchema.FIELD_PURCHASED_AT))
        .refundRequestedAt(readInstant(
            item,
            EmojiItemEntitlementDdbSchema.FIELD_REFUND_REQUESTED_AT))
        .refundedAt(readInstant(item, EmojiItemEntitlementDdbSchema.FIELD_REFUNDED_AT))
        .purchaseIdempotencyKey(readS(
            item,
            EmojiItemEntitlementDdbSchema.FIELD_PURCHASE_IDEMPOTENCY_KEY))
        .refundIdempotencyKey(readS(
            item,
            EmojiItemEntitlementDdbSchema.FIELD_REFUND_IDEMPOTENCY_KEY))
        .createdAt(readInstant(item, EmojiItemEntitlementDdbSchema.FIELD_CREATED_AT))
        .updatedAt(readInstant(item, EmojiItemEntitlementDdbSchema.FIELD_UPDATED_AT))
        .ver(readLong(item, EmojiItemEntitlementDdbSchema.FIELD_VER))
        .build();
  }

  private static String readS(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.s() == null || value.s().isBlank()) {
      return null;
    }
    return value.s();
  }

  private static Instant readInstant(Map<String, AttributeValue> item, String fieldName) {
    String value = readS(item, fieldName);
    return value == null ? null : Instant.parse(value);
  }

  private static List<String> readStringList(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.l() == null) return List.of();
    return value.l().stream().map(AttributeValue::s).filter(v -> v != null && !v.isBlank()).toList();
  }

  private static Long readLong(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.n() == null || value.n().isBlank()) {
      return null;
    }
    return Long.parseLong(value.n());
  }

  private static Boolean readBoolean(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    return value == null || value.bool() == null ? null : value.bool();
  }
}
