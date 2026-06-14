package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.domain.support.PaymentAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreatePaymentCommand {

  private final String orderId;
  private final String idempotencyKey;
  private final String itemTargetId;
  private final BigDecimal price;
  private final Long productQty;
  private final String provider;
  private final String providerPaymentKey;
  private final String providerStatus;

  @Builder
  private CreatePaymentCommand(
      String orderId,
      String idempotencyKey,
      String itemTargetId,
      BigDecimal price,
      Long productQty,
      String provider,
      String providerPaymentKey,
      String providerStatus) {

    validateAll(
        orderId,
        idempotencyKey,
        itemTargetId,
        price,
        productQty,
        provider,
        providerPaymentKey,
        providerStatus);

    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
    this.itemTargetId = itemTargetId;
    this.price = price;
    this.productQty = productQty;
    this.provider = provider;
    this.providerPaymentKey = providerPaymentKey;
    this.providerStatus = providerStatus;
  }

  private static void validateAll(
      String orderId,
      String idempotencyKey,
      String itemTargetId,
      BigDecimal price,
      Long productQty,
      String provider,
      String providerPaymentKey,
      String providerStatus) {

    // 1) ?⑤벏????명??野꺜筌?
    ValidationAssert.ValidationErrors errors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("orderId", orderId),
            () -> ValidationAssert.requireNonBlank("itemTargetId", itemTargetId));

    // 2) Payment ?袁⑤굡 野꺜筌?
    ValidationAssert.ValidationErrors paymentErrors =
        ValidationAssert.collect(
            () -> ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey),
            () -> PaymentAssert.requireProductPrice("price", price),
            () -> PaymentAssert.requireProductQty("productQty", productQty),
            () -> PaymentAssert.requireProvider("provider", provider),
            () -> ValidationAssert.requireNonBlank("providerPaymentKey", providerPaymentKey),
            () -> ValidationAssert.requireNonBlank("providerStatus", providerStatus));

    // 3) ?癒?쑎 癰귣쵑鍮
    errors.merge(paymentErrors);

    // 4) 野껉퀣????됱뇚嚥?癰궰??
    if (errors.hasErrors()) {
      throw new PaymentCustomException(
          PaymentExceptionCode.REQUIRED_FIELDS,
          errors.joinedMessage());
    }
  }

  public static CreatePaymentCommand of(
      String orderId,
      String idempotencyKey,
      String itemTargetId,
      BigDecimal price,
      Long productQty,
      String provider,
      String providerPaymentKey,
      String providerStatus) {

    return CreatePaymentCommand.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .itemTargetId(itemTargetId)
        .price(price)
        .productQty(productQty)
        .provider(provider)
        .providerPaymentKey(providerPaymentKey)
        .providerStatus(providerStatus)
        .build();
  }
}