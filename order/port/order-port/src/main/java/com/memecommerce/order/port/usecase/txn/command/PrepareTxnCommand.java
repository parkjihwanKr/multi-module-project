package com.memecommerce.order.port.usecase.txn.command;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import java.time.Duration;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PrepareTxnCommand {

  public enum PrepareMode { NEW, REUSE, OVERWRITE }

  private final PrepareMode mode;

  // NEW / OVERWRITE?먯꽌 ?ъ슜
  private final String orderId;
  private final String idempotencyKey;

  // 怨듯넻
  private final String productId;
  private final long quantity;
  private final String orderedSub;
  private final Duration holdTtl;

  // ?섎졊???뺣낫
  private final Boolean useProfileShippingInfo;
  private final String recipientName;
  private final String recipientPhoneNumber;
  private final String recipientAddress;
  private final String shippingMemo;

  // 以묐났 耳?댁뒪
  private final String prevOrderId; // REUSE/OVERWRITE ?꾩닔
  private final long prevQuantity;  // OVERWRITE ?꾩닔

  private final String expectedPrevIdempotencyKey;
  private final String itemOwnerSub;
  private final String itemOwnerNickname;

  @Builder
  private PrepareTxnCommand(
      PrepareMode mode, String orderId, String idempotencyKey, String productId,
      long quantity, String orderedSub, Duration holdTtl,
      Boolean useProfileShippingInfo, String recipientName,
      String recipientPhoneNumber, String recipientAddress, String shippingMemo,
      String prevOrderId, long prevQuantity, String expectedPrevIdempotencyKey,
      String itemOwnerSub, String itemOwnerNickname) {
    DomainAssert.requireNonNull("mode", mode);
    DomainAssert.requireNonBlank("productId", productId);
    OrderAssert.requirePositiveQuantity(quantity);
    DomainAssert.requireNonBlank("orderedSub", orderedSub);

    // REUSE??"?곌린 ?놁쓬"?대?濡?TTL/?섎졊??寃利앹쓣 媛뺤젣?섏? ?딆쓬
    if (mode != PrepareMode.REUSE) {
      DomainAssert.requireNonNull("holdTtl", holdTtl);
      DomainAssert.requireNonBlank("itemOwnerSub", itemOwnerSub);
      DomainAssert.requireNonBlank("itemOwnerNickname", itemOwnerNickname);

      // ?꾨줈??諛곗넚?뺣낫瑜??곗? ?딆쑝硫? ?섎졊???꾨뱶???꾩닔濡?諛쏅뒗 寃??덉쟾
      // (?뺤콉?쇰줈 鍮쇰룄 ?섏?留? txn 而ㅻ㎤?쒖뿉?쒕룄 理쒖냼?쒖쓽 遺덈?議곌굔 蹂댁옣)
      if (!Boolean.TRUE.equals(useProfileShippingInfo)) {
        DomainAssert.requireNonBlank("recipientName", recipientName);
        DomainAssert.requireNonBlank("recipientPhoneNumber", recipientPhoneNumber);
        DomainAssert.requireNonBlank("recipientAddress", recipientAddress);
      }
    }

    switch (mode) {
      case NEW -> {
        DomainAssert.requireNonBlank("orderId", orderId);
        OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
      }
      case REUSE -> {
        DomainAssert.requireNonBlank("prevOrderId", prevOrderId);
        OrderAssert.requireIdempotencyKey(
            "expectedPrevIdempotencyKey", expectedPrevIdempotencyKey);
      }
      case OVERWRITE -> {
        DomainAssert.requireNonBlank("orderId", orderId);
        OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
        DomainAssert.requireNonBlank("prevOrderId", prevOrderId);
        OrderAssert.requirePositiveQuantity(prevQuantity);
      }
    }

    this.mode = mode;
    this.orderId = orderId;
    this.idempotencyKey =
        idempotencyKey == null
            ? null
            : OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.productId = productId;
    this.quantity = OrderAssert.requirePositiveQuantity(quantity);
    this.orderedSub = orderedSub;
    this.holdTtl = holdTtl;

    this.useProfileShippingInfo = useProfileShippingInfo;
    this.recipientName = recipientName;
    this.recipientPhoneNumber = recipientPhoneNumber;
    this.recipientAddress = recipientAddress;
    this.shippingMemo = shippingMemo;

    this.prevOrderId = prevOrderId;
    this.prevQuantity = prevQuantity;
    this.expectedPrevIdempotencyKey =
        expectedPrevIdempotencyKey == null
            ? null
            : OrderAssert.requireIdempotencyKey(
                "expectedPrevIdempotencyKey", expectedPrevIdempotencyKey);
    this.itemOwnerNickname = itemOwnerNickname;
    this.itemOwnerSub = itemOwnerSub;
  }
}
