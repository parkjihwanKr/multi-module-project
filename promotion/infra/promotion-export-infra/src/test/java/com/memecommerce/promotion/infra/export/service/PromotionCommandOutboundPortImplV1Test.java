package com.memecommerce.promotion.infra.export.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.factory.PromotionFactory;
import com.memecommerce.promotion.infra.export.repository.PromotionOutboundDdbAdapterV1;
import com.memecommerce.promotion.infra.register.repository.RegisterPromotionTxnDdbAdapterV1;
import com.memecommerce.promotion.infra.repository.PromotionTxnDdbAdapterV1;
import com.memecommerce.promotion.port.export.usecase.command.CancelPromotionForRefundCommand;
import com.memecommerce.promotion.port.usecase.command.PatchPromotionCommand;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PromotionCommandOutboundPortImplV1Test {
  private static final Instant NOW = Instant.parse("2026-10-15T00:00:00Z");
  private final PromotionOutboundDdbAdapterV1 adapter = mock(PromotionOutboundDdbAdapterV1.class);
  private final PromotionTxnDdbAdapterV1 txnAdapter = mock(PromotionTxnDdbAdapterV1.class);
  private final PromotionCommandOutboundPortImplV1 service =
      new PromotionCommandOutboundPortImplV1(
          adapter,
          Clock.fixed(NOW, ZoneOffset.UTC),
          new PromotionFactory(),
          mock(RegisterPromotionTxnDdbAdapterV1.class),
          txnAdapter);

  @Test
  void refundCancellationUsesCurrentStatusAndInjectedClock() {
    when(adapter.getById("promotion-1"))
        .thenReturn(
            Optional.of(
                Promotion.builder()
                    .id("promotion-1")
                    .userSub("user-1")
                    .status(PromotionStatus.ACTIVE)
                    .build()));

    service.cancelForRefund(CancelPromotionForRefundCommand.of("promotion-1"));

    ArgumentCaptor<PatchPromotionCommand> command =
        ArgumentCaptor.forClass(PatchPromotionCommand.class);
    verify(txnAdapter).patch(command.capture(), eq(NOW));
    assertEquals(PromotionStatus.CANCELLED, command.getValue().getStatus());
    assertEquals(PromotionStatus.ACTIVE, command.getValue().getExpectedStatus());
    assertEquals("promotion-1", command.getValue().getId());
  }

  @Test
  void repeatedCancellationDoesNotWriteAnotherTransaction() {
    when(adapter.getById("promotion-1"))
        .thenReturn(
            Optional.of(
                Promotion.builder().id("promotion-1").status(PromotionStatus.CANCELLED).build()));

    service.cancelForRefund(CancelPromotionForRefundCommand.of("promotion-1"));

    verifyNoInteractions(txnAdapter);
  }

  @Test
  void missingPromotionDoesNotWriteCancellation() {
    when(adapter.getById("promotion-1")).thenReturn(Optional.empty());

    assertThrows(
        PromotionCustomException.class,
        () -> service.cancelForRefund(CancelPromotionForRefundCommand.of("promotion-1")));

    verifyNoInteractions(txnAdapter);
  }
}
