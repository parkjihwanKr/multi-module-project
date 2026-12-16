package com.memecommerce.order.infra.burst.prepare;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.burst.prepare.service.BurstPrepareEmojiItemOrderServiceImplV1;
import com.memecommerce.order.infra.ddb.repository.OrderLineDdbAdapterV1;
import com.memecommerce.order.port.usecase.command.PrepareOrderLinesCommand;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;

class BurstPrepareOrderCommandTest {
  @ParameterizedTest
  @EnumSource(value = OrderType.class, names = {"EMOJI", "MEME_EMOJI"})
  void infraAssemblesDigitalOrderFromCommandWithoutExternalTables(OrderType type) {
    var ddb = mock(DynamoDbClient.class);
    Instant now = Instant.parse("2026-10-30T00:00:00Z");
    var service = new BurstPrepareEmojiItemOrderServiceImplV1(
        new OrderLineDdbAdapterV1(ddb, "orders", "outbox", null),
        new OrderFactory(), Clock.fixed(now, ZoneOffset.UTC));
    var command = PrepareOrderLinesCommand.builder().id("order-1").orderedSub("buyer")
        .idempotencyKey("request-1").quantity(1).totalPrice(new BigDecimal("100"))
        .lines(List.of(PrepareOrderLinesCommand.Line.builder().targetType(type).targetId("item-1")
            .quantity(1).unitPrice(new BigDecimal("100")).totalPrice(new BigDecimal("100")).build())).build();
    var saved = service.prepare(command);
    assertEquals(OrderStatus.PAYMENT_PENDING, saved.getStatus());
    assertEquals(now, saved.getCreatedAt());
    assertEquals("GENERAL", saved.getStorageScope());
    assertEquals(type, saved.getLines().get(0).getTargetType());
    assertNull(saved.getLines().get(0).getReservationId());
    var transaction = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(transaction.capture());
    assertTrue(transaction.getValue().transactItems().stream().allMatch(item ->
        item.put() != null ? List.of("orders", "outbox").contains(item.put().tableName())
            : "orders".equals(item.update().tableName())));
    verifyNoMoreInteractions(ddb);
  }
}
