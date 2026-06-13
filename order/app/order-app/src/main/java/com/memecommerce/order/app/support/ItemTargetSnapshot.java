package com.memecommerce.order.app.support;

import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ItemTargetSnapshot {

  private final ProductSnapshot productSnapshot;
  private final EmojiPackSnapshot emojiPackSnapshot;
  private final MemeEmojiPackSnapshot memeEmojiPackSnapshot;

  @Builder
  public ItemTargetSnapshot(
      ProductSnapshot productSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPackSnapshot memeEmojiPackSnapshot) {

    validateExactlyOneSnapshot(productSnapshot, emojiPackSnapshot, memeEmojiPackSnapshot);
    this.productSnapshot = productSnapshot;
    this.emojiPackSnapshot = emojiPackSnapshot;
    this.memeEmojiPackSnapshot = memeEmojiPackSnapshot;
  }

  private static void validateExactlyOneSnapshot(
      ProductSnapshot productSnapshot,
      EmojiPackSnapshot emojiPackSnapshot,
      MemeEmojiPackSnapshot memeEmojiPackSnapshot) {
    int nonNullCount = 0;
    if (productSnapshot != null) {
      nonNullCount++;
    }
    if (emojiPackSnapshot != null) {
      nonNullCount++;
    }
    if (memeEmojiPackSnapshot != null) {
      nonNullCount++;
    }

    if (nonNullCount != 1) {
      throw new IllegalArgumentException("ItemTargetSnapshot은 하나의 target snapshot만 가질 수 있습니다.");
    }
  }

  public static ItemTargetSnapshot productSnapshot(ProductSnapshot productSnapshot){
    return ItemTargetSnapshot.builder()
        .productSnapshot(productSnapshot)
        .build();
  }

  public static ItemTargetSnapshot emojiPackSnapshot(EmojiPackSnapshot emojiPackSnapshot){
    return ItemTargetSnapshot.builder()
        .emojiPackSnapshot(emojiPackSnapshot)
        .build();
  }

  public static ItemTargetSnapshot memeEmojiPackSnapshot(MemeEmojiPackSnapshot memeEmojiPackSnapshot){
    return ItemTargetSnapshot.builder()
        .memeEmojiPackSnapshot(memeEmojiPackSnapshot)
        .build();
  }

  public OrderType getTargetType() {
    if (productSnapshot != null) {
      return OrderType.PRODUCT;
    }
    if (emojiPackSnapshot != null) {
      return OrderType.EMOJI;
    }
    return OrderType.MEME_EMOJI;
  }

  public String getTargetId() {
    if (productSnapshot != null) {
      return productSnapshot.getId();
    }
    if (emojiPackSnapshot != null) {
      return emojiPackSnapshot.getId();
    }
    return memeEmojiPackSnapshot.getId();
  }

  public BigDecimal getPrice() {
    if (productSnapshot != null) {
      return productSnapshot.getPrice();
    }
    if (emojiPackSnapshot != null) {
      return emojiPackSnapshot.getPrice();
    }
    return memeEmojiPackSnapshot.getPrice();
  }

  public boolean requiresInventoryReservation() {
    return productSnapshot != null;
  }

  public boolean requiresShippingInfo() {
    return productSnapshot != null;
  }

    /**
     * TODO:
     *  ---- 상품/주문/결제 프로세스 ----
     *  1. PG 결제 승인/환불 및 Payment 저장 책임은 Payment 모듈로 통합한다.
     *  2. 주문 생성/주문 이력/OrderType별 주문 관리는 Order 모듈에서 담당한다.
     *  3. Product, Emoji, MemeEmoji의 결제 완료 이후 상태 변경은 각 도메인 후속 처리로 분리한다.
     *  4. Emoji는 approve 이후 prepareOrder -> confirmOrderPayment 흐름을 추가한다.
     *  5. MemeEmoji는 approveDraft -> prepareOrder -> confirmOrderPayment -> markPaymentConfirmed -> submitFinals 흐름으로 변경한다.
     *  6. Product / Emoji / MemeEmoji 통합 주문 조회는 Order 모듈에서 제공한다.
     *  7. MemeEmoji와 같은 경우는 client에서 prepareOrder 프로세스 핸들러 유도
     *  8. Promotion의 결제 과정도 Payment 모듈 안에 편입
     *  ---- MyPage 프로세스 ----
     *  1. myPage에 해당하는 프로세스 구현
     */
}
