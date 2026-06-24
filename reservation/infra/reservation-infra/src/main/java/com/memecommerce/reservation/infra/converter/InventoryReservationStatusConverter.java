package com.memecommerce.reservation.infra.converter;

import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import software.amazon.awssdk.enhanced.dynamodb.AttributeConverter;
import software.amazon.awssdk.enhanced.dynamodb.AttributeValueType;
import software.amazon.awssdk.enhanced.dynamodb.EnhancedType;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class InventoryReservationStatusConverter implements AttributeConverter<InventoryReservationStatus> {

  @Override
  public AttributeValue transformFrom(InventoryReservationStatus input) {
    // null은 그대로 null로 두는게 안전 (기본값 강제 X)
    if (input == null) return AttributeValue.fromNul(true);
    return AttributeValue.fromS(input.getCode());
  }

  @Override
  public InventoryReservationStatus transformTo(AttributeValue av) {
    if (av == null) return null;
    if (av.nul() != null && av.nul()) return null;
    String s = av.s();
    if (s == null || s.isBlank()) return null;
    return InventoryReservationStatus.from(s);
  }

  @Override
  public EnhancedType<InventoryReservationStatus> type() {
    return EnhancedType.of(InventoryReservationStatus.class);
  }

  @Override
  public AttributeValueType attributeValueType() {
    return AttributeValueType.S;
  }
}
