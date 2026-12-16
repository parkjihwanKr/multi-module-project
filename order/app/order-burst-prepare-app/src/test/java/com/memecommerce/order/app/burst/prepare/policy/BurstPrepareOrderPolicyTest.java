package com.memecommerce.order.app.burst.prepare.policy;

import static org.junit.jupiter.api.Assertions.*;

import com.memecommerce.order.app.burst.prepare.snapshot.BurstOrderTargetSnapshot;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BurstPrepareOrderPolicyTest {
  final BurstPrepareProductOrderPolicy product = new BurstPrepareProductOrderPolicy();
  final BurstPrepareEmojiItemOrderPolicy emoji = new BurstPrepareEmojiItemOrderPolicy();

  @Test
  void productPolicyOwnsPhysicalReservationAndRejectsDigitalTargets() {
    var request = request("PRODUCT");
    var command = product.planLineCommand(request, product.lineOrderId(request), request.getItems(),
        List.of(snapshot("PRODUCT", "ON_SALE")), null);
    assertNotNull(command.lines().get(0).reservationId());
    var digital = request("EMOJI");
    assertThrows(OrderCustomException.class, () -> product.planLineCommand(digital,
        product.lineOrderId(digital), digital.getItems(), List.of(snapshot("EMOJI", "ON_SALE")), null));
  }

  @ParameterizedTest
  @ValueSource(strings = {"EMOJI", "MEME_EMOJI"})
  void digitalPolicyCreatesDigitalCommandAndRequiresAnOnSaleTarget(String type) {
    var request = request(type);
    var command = emoji.planLineCommand(request, emoji.lineOrderId(request), request.getItems(),
        List.of(snapshot(type, "ON_SALE")), null);
    assertNull(command.lines().get(0).reservationId());
    assertEquals(OrderType.findByCodeOrName(type).orElseThrow(), command.lines().get(0).targetType());
    assertThrows(OrderCustomException.class, () -> emoji.planLineCommand(request,
        emoji.lineOrderId(request), request.getItems(), List.of(snapshot(type, "SOLD_OUT")), null));
  }

  @Test
  void digitalPolicyRejectsPhysicalTargetsIndependentlyOfTheApplicationService() {
    var request = request("PRODUCT");
    assertThrows(OrderCustomException.class, () -> emoji.planLineCommand(request,
        emoji.lineOrderId(request), request.getItems(), List.of(snapshot("PRODUCT", "ON_SALE")), null));
  }

  static PrepareOrderLineRequest request(String type) {
    return PrepareOrderLineRequest.of("buyer", UUID.randomUUID().toString(),
        List.of(PrepareOrderLineRequest.Item.of("item", type, 1, new BigDecimal("100"), null)),
        false, "recipient", "01012345678", "Seoul", null);
  }
  static BurstOrderTargetSnapshot snapshot(String type, String status) {
    return BurstOrderTargetSnapshot.builder().targetId("item")
        .targetType(OrderType.findByCodeOrName(type).orElseThrow()).price(new BigDecimal("100"))
        .status(status).ownerSub("seller").build();
  }
}
