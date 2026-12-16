package com.memecommerce.order.infra.event.export.constants;

public class OrderOutboxOutboundDdbExpressions {
  private OrderOutboxOutboundDdbExpressions() {}

  public static final String CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME =
      conditionAttributeNotExistsIdName();

  public static String conditionAttributeNotExistsIdName() {
    return "attribute_not_exists(" + OrderOutboxOutboundDdbTokens.NAME_ID + ")";
  }
}
