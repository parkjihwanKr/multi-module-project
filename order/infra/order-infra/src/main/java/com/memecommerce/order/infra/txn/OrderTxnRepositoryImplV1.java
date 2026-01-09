package com.memecommerce.order.infra.txn;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV1;
import com.memecommerce.order.port.usecase.command.CancelPaidTxnCommand;
import com.memecommerce.order.port.usecase.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.command.CreateTxnCommand;
import com.memecommerce.order.port.usecase.command.PrepareTxnCommand;
import com.memecommerce.order.port.usecase.result.CancelTxnResult;
import com.memecommerce.order.port.usecase.result.CreateTxnResult;
import com.memecommerce.order.port.usecase.result.PrepareTxnResult;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

@RequiredArgsConstructor
public class OrderTxnRepositoryImplV1 implements OrderTxnRepositoryV1 {
  private final DynamoDbClient dynamoDb;
  private final Clock clock;
  private final String orderTable;
  private final String reservationTable;
  private final String inventoryTable;
  // 추가
  private final String paymentTable;
  private final String refundOutboxTable;

  @Override
  public PrepareTxnResult prepare(PrepareTxnCommand cmd) {
    Instant now = Instant.now(clock);

    // 0) mode 분기
    return switch (cmd.getMode()) {
      case NEW -> prepareNew(cmd, now);
      case REUSE -> prepareReuse(cmd, now);
      case OVERWRITE -> prepareOverwrite(cmd, now);
    };
  }

  private PrepareTxnResult prepareNew(PrepareTxnCommand cmd, Instant now) {
    Instant expiresAt = now.plus(cmd.getHoldTtl());

    Put putOrder = Put.builder()
        .tableName(orderTable)
        .item(
            orderItemForPrepare(
                cmd.getOrderId(), cmd.getIdempotencyKey(), cmd.getProductId(),
                cmd.getQuantity(), cmd.getOrderedSub(), now,
                cmd.getUseProfileShippingInfo(),
                cmd.getRecipientName(),
                cmd.getRecipientPhoneNumber(),
                cmd.getRecipientAddress(),
                cmd.getShippingMemo()))
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk", "id"))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    Put putReservation = Put.builder()
        .tableName(reservationTable)
        .item(reservationItemForHold(cmd.getOrderId(), cmd.getProductId(), cmd.getQuantity(),
            cmd.getOrderedSub(), cmd.getIdempotencyKey(), expiresAt))
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk", "orderId"))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    Update decInventory = Update.builder()
        .tableName(inventoryTable)
        .key(Map.of("productId", s(cmd.getProductId())))
        .updateExpression("SET #avail = #avail - :q, #updatedAt = :now")
        .conditionExpression("attribute_exists(#pk) AND #avail >= :q")
        .expressionAttributeNames(
            Map.of("#pk", "productId", "#avail", "availableQty", "#updatedAt", "updatedAt"))
        .expressionAttributeValues(
            Map.of(":q", n(cmd.getQuantity()), ":now", n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    TransactWriteItemsRequest req = TransactWriteItemsRequest.builder()
        .transactItems(
            TransactWriteItem.builder().put(putOrder).build(),
            TransactWriteItem.builder().put(putReservation).build(),
            TransactWriteItem.builder().update(decInventory).build()
        )
        .build();

    try {
      dynamoDb.transactWriteItems(req);
      return PrepareTxnResult.builder()
          .orderId(cmd.getOrderId())
          .idempotencyKey(cmd.getIdempotencyKey())
          .expiresAt(expiresAt)
          .duplicated(false)
          .build();
    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  /**
   * REUSE: 기존 reservation이 아직 HELD & 미만료면 그대로 반환 (쓰기 없음)
   * - Policy에서 30초 규칙 검증을 이미 하고 있어도
   *   repo에서 "최종 진실"을 한 번 더 확인하는 게 안전.
   */
  private PrepareTxnResult prepareReuse(PrepareTxnCommand cmd, Instant now) {
    Map<String, AttributeValue> res = getReservationOrNull(cmd.getPrevOrderId());
    if (res == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);

    String status = res.get("status") != null ? res.get("status").s() : null;
    long expiresAtMillis = res.get("expiresAt") != null ? Long.parseLong(res.get("expiresAt").n()) : 0L;

    if (!"HELD".equals(status))
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    if (expiresAtMillis <= now.toEpochMilli())
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);

    // 기존 검증들
    if (!cmd.getProductId().equals(res.get("productId").s()))
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    if (cmd.getQuantity() != Long.parseLong(res.get("quantity").n()))
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    if (!cmd.getOrderedSub().equals(res.get("orderedSub").s()))
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);

    String prevIdem = res.get("idempotencyKey") != null
        ? res.get("idempotencyKey").s() : null;
    if (prevIdem == null || !prevIdem.equals(cmd.getExpectedPrevIdempotencyKey())) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }

    return PrepareTxnResult.builder()
        .orderId(cmd.getPrevOrderId())
        .idempotencyKey(prevIdem)
        .expiresAt(Instant.ofEpochMilli(expiresAtMillis))
        .duplicated(true)
        .build();
  }

  /**
   * OVERWRITE: (1) 기존 order cancel (2) 기존 reservation release (3) 재고 보정 (4) 신규 prepare
   * - 전부 한 트랜잭션으로 묶어야 "중복 hold / 재고 이중 차감"이 안 생김.
   */
  private PrepareTxnResult prepareOverwrite(PrepareTxnCommand cmd, Instant now) {
    Instant expiresAt = now.plus(cmd.getHoldTtl());

    // 1) 기존 Order PREPARE -> CANCELLED
    Update cancelOldOrder = Update.builder()
        .tableName(orderTable)
        .key(Map.of("id", s(cmd.getPrevOrderId())))
        .updateExpression("SET #st = :cancel, #updatedAt = :now")
        .conditionExpression("attribute_exists(#pk) AND #st = :prepare")
        .expressionAttributeNames(Map.of("#pk", "id", "#st", "status", "#updatedAt", "updatedAt"))
        .expressionAttributeValues(Map.of(
            ":prepare", s("PREPARE"),
            ":cancel", s("CANCELLED"),
            ":now", n(now.toEpochMilli())
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 2) 기존 Reservation HELD -> RELEASED (미만료 조건)
    Update releaseOldReservation = Update.builder()
        .tableName(reservationTable)
        .key(Map.of("orderId", s(cmd.getPrevOrderId())))
        .updateExpression("SET #st = :released")
        .conditionExpression("attribute_exists(#pk) AND #st = :held AND #expiresAt > :now AND #pid = :pid")
        .expressionAttributeNames(Map.of(
            "#pk", "orderId",
            "#st", "status",
            "#expiresAt", "expiresAt",
            "#pid", "productId"
        ))
        .expressionAttributeValues(Map.of(
            ":held", s("HELD"),
            ":released", s("RELEASED"),
            ":now", n(now.toEpochMilli()),
            ":pid", s(cmd.getProductId())
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 3) 재고 보정: availableQty = availableQty + prevQty - newQty
    long oldQ = cmd.getPrevQuantity();
    long newQ = cmd.getQuantity();

    Update adjustInventory = Update.builder()
        .tableName(inventoryTable)
        .key(Map.of("productId", s(cmd.getProductId())))
        .updateExpression("SET #avail = #avail + :oldq - :newq, #updatedAt = :now")
        .conditionExpression("attribute_exists(#pk) AND (#avail + :oldq) >= :newq")
        .expressionAttributeNames(Map.of(
            "#pk", "productId",
            "#avail", "availableQty",
            "#updatedAt", "updatedAt"
        ))
        .expressionAttributeValues(Map.of(
            ":oldq", n(oldQ),
            ":newq", n(newQ),
            ":now", n(now.toEpochMilli())
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 4) 신규 Order Put
    Put putNewOrder = Put.builder()
        .tableName(orderTable)
        .item(orderItemForPrepare(
            cmd.getOrderId(), cmd.getIdempotencyKey(), cmd.getProductId(),
            cmd.getQuantity(), cmd.getOrderedSub(), now,
            cmd.getUseProfileShippingInfo(), cmd.getRecipientName(),
            cmd.getRecipientPhoneNumber(), cmd.getRecipientAddress(),
            cmd.getShippingMemo()))
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk", "id"))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 5) 신규 Reservation Put
    Put putNewReservation = Put.builder()
        .tableName(reservationTable)
        .item(reservationItemForHold(cmd.getOrderId(), cmd.getProductId(), cmd.getQuantity(),
            cmd.getOrderedSub(), cmd.getIdempotencyKey(), expiresAt))
        .conditionExpression("attribute_not_exists(#pk)")
        .expressionAttributeNames(Map.of("#pk", "orderId"))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    TransactWriteItemsRequest req = TransactWriteItemsRequest.builder()
        .transactItems(
            TransactWriteItem.builder().update(cancelOldOrder).build(),
            TransactWriteItem.builder().update(releaseOldReservation).build(),
            TransactWriteItem.builder().update(adjustInventory).build(),
            TransactWriteItem.builder().put(putNewOrder).build(),
            TransactWriteItem.builder().put(putNewReservation).build()
        )
        .build();

    try {
      dynamoDb.transactWriteItems(req);
      return PrepareTxnResult.builder()
          .orderId(cmd.getOrderId())
          .idempotencyKey(cmd.getIdempotencyKey())
          .expiresAt(expiresAt)
          .duplicated(true)
          .build();
    } catch (TransactionCanceledException tce) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public CreateTxnResult create(CreateTxnCommand command) {
    Instant now = Instant.now(clock);

    // 0) Payment upsert (id = orderId)
    // - 없으면 생성, 있으면 갱신
    // - 멱등 재시도: 동일 paymentKey면 허용
    Map<String, String> names = new HashMap<>();
    names.put("#id", "id");
    names.put("#paymentKeyId", "paymentKeyId");
    names.put("#orderId", "orderId");
    names.put("#productId", "productId");
    names.put("#orderedSub", "orderedSub");
    names.put("#idem", "idempotencyKey");
    names.put("#provider", "provider");
    names.put("#method", "method");
    names.put("#status", "status");
    names.put("#providerStatus", "providerStatus");
    names.put("#createdAt", "createdAt");
    names.put("#updatedAt", "updatedAt");

    Update upsertPayment = Update.builder()
        .tableName(paymentTable)
        .key(Map.of("id", s(command.getOrderId())))
        .updateExpression(
            "SET #orderId = :oid, #productId = :pid, #orderedSub = :sub, #idem = :idem, " +
                "    #paymentKeyId = :pk, #provider = :prov, #method = :mth, " +
                "    #status = :st, #providerStatus = :ps, " +
                "    #updatedAt = :now, " +
                "    #createdAt = if_not_exists(#createdAt, :now)"
        )
        .conditionExpression("attribute_not_exists(#id) OR #paymentKeyId = :pk")
        .expressionAttributeNames(names)
        .expressionAttributeValues(Map.of(
            ":oid", s(command.getOrderId()),
            ":pid", s(command.getProductId()),
            ":sub", s(command.getOrderedSub()),
            ":idem", s(command.getIdempotencyKey()),
            ":pk", s(command.getPaymentKey()),
            ":prov", s(command.getPaymentProvider() == null ? "" : command.getPaymentProvider()),
            ":mth", s(command.getPaymentMethod() == null ? "" : command.getPaymentMethod()),
            ":st", s("SUCCEEDED"),
            ":ps", s("DONE"),
            ":now", n(now.toEpochMilli())
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 1) 주문 PREPARE -> CONFIRM
    Update confirmOrder = Update.builder()
        .tableName(orderTable)
        .key(Map.of("id", s(command.getOrderId())))
        .updateExpression(
            "SET #st = :confirm, #paymentKey = :pk, #paymentProvider = :pp, #paymentMethod = :pm, #updatedAt = :now")
        .conditionExpression(
            "attribute_exists(#id) AND #st = :prepare AND #pid = :pid AND #sub = :sub AND #idem = :idem")
        .expressionAttributeNames(Map.of(
            "#id", "id", "#st", "status",
            "#pid", "productId", "#sub", "orderedSub",
            "#idem", "idempotencyKey", "#paymentKey", "paymentKey",
            "#paymentProvider", "paymentProvider", "#paymentMethod", "paymentMethod",
            "#updatedAt", "updatedAt"))
        .expressionAttributeValues(Map.of(
            ":prepare", s("PREPARE"),
            ":confirm", s("CONFIRM"),
            ":pid", s(command.getProductId()),
            ":sub", s(command.getOrderedSub()),
            ":idem", s(command.getIdempotencyKey()),
            ":pk", s(command.getPaymentKey()),
            ":pp", s(command.getPaymentProvider() == null ? "" : command.getPaymentProvider()),
            ":pm", s(command.getPaymentMethod() == null ? "" : command.getPaymentMethod()),
            ":now", n(now.toEpochMilli())
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 2) Reservation HELD -> CONSUMED
    Update consumeReservation = Update.builder()
        .tableName(reservationTable)
        .key(Map.of("orderId", s(command.getOrderId())))
        .updateExpression("SET #st = :consumed")
        .conditionExpression(
            "attribute_exists(#pk) "
                + "AND #st = :held "
                + "AND #expiresAt > :now "
                + "AND #pid = :pid "
                + "AND #sub = :sub "
                + "AND #idem = :idem")
        .expressionAttributeNames(Map.of(
            "#pk", "orderId", "#st", "status",
            "#expiresAt", "expiresAt", "#pid", "productId",
            "#sub", "orderedSub", "#idem", "idempotencyKey"))
        .expressionAttributeValues(Map.of(
            ":held", s("HELD"), ":consumed", s("CONSUMED"),
            ":now", n(now.toEpochMilli()), ":pid", s(command.getProductId()),
            ":sub", s(command.getOrderedSub()), ":idem", s(command.getIdempotencyKey())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 3) 트랜잭션: payment upsert + reservation consume + order confirm
    TransactWriteItemsRequest req = TransactWriteItemsRequest.builder()
        .transactItems(
            TransactWriteItem.builder().update(upsertPayment).build(),
            TransactWriteItem.builder().update(consumeReservation).build(),
            TransactWriteItem.builder().update(confirmOrder).build()
        )
        .build();

    try {
      dynamoDb.transactWriteItems(req);

      Map<String, AttributeValue> order = getOrderOrNull(command.getOrderId());
      Map<String, AttributeValue> res = getReservationOrNull(command.getOrderId());
      if (order == null || res == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);

      return CreateTxnResult.builder()
          .orderId(command.getOrderId())
          .idempotencyKey(command.getIdempotencyKey())
          .expiresAt(Instant.ofEpochMilli(Long.parseLong(res.get("expiresAt").n())))
          .productId(getS(order, "productId"))
          .quantity(Long.parseLong(order.get("quantity").n()))
          .productOwnerSub(getS(order, "productOwnerSub")) // 없으면 null
          .orderedSub(getS(order, "orderedSub"))
          .orderStatus(getS(order, "status"))
          .duplicated(false)
          .build();

    } catch (TransactionCanceledException tce) {
      // 기존 멱등 재시도 처리 유지 (order+reservation 기준)
      Map<String, AttributeValue> order = getOrderOrNull(command.getOrderId());
      Map<String, AttributeValue> res = getReservationOrNull(command.getOrderId());

      if (order != null && res != null) {
        String orderStatus = getS(order, "status");
        String resStatus = getS(res, "status");

        String orderIdem = getS(order, "idempotencyKey");
        String resIdem = getS(res, "idempotencyKey");

        String orderPaymentKey = getS(order, "paymentKey");

        boolean idemOk = command.getIdempotencyKey() != null
            && command.getIdempotencyKey().equals(orderIdem)
            && command.getIdempotencyKey().equals(resIdem);

        boolean paymentOk = command.getPaymentKey() != null
            && command.getPaymentKey().equals(orderPaymentKey);

        if ("CONFIRM".equals(orderStatus) && "CONSUMED".equals(resStatus) && idemOk && paymentOk) {
          return CreateTxnResult.builder()
              .orderId(command.getOrderId())
              .idempotencyKey(command.getIdempotencyKey())
              .expiresAt(Instant.ofEpochMilli(Long.parseLong(res.get("expiresAt").n())))
              .productId(getS(order, "productId"))
              .quantity(Long.parseLong(order.get("quantity").n()))
              .productOwnerSub(getS(order, "productOwnerSub")) // 없으면 null
              .orderedSub(getS(order, "orderedSub"))
              .orderStatus(getS(order, "status"))
              .duplicated(true)
              .build();
        }
      }

      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public CancelTxnResult cancel(CancelTxnCommand command) {
    Instant now = Instant.now(clock);

    String cancelReason = command.getReason();
    if (cancelReason == null || cancelReason.isBlank()) cancelReason = "OTHER";

    // 1) Order: PREPARE -> CANCELLED (+ cancelledAt, cancelReason)
    Update cancelOrder = Update.builder()
        .tableName(orderTable)
        .key(Map.of("id", s(command.getId())))
        .updateExpression("SET #st = :cancel, #updatedAt = :now, #cancelledAt = :now, #cancelReason = :cr")
        .conditionExpression(
            "attribute_exists(#id) AND #st = :prepare AND #pid = :pid AND #sub = :sub AND #idem = :idem")
        .expressionAttributeNames(Map.of(
            "#id", "id",
            "#st", "status",
            "#pid", "productId",
            "#sub", "orderedSub",
            "#idem", "idempotencyKey",
            "#updatedAt", "updatedAt",
            "#cancelledAt", "cancelledAt",
            "#cancelReason", "cancelReason"
        ))
        .expressionAttributeValues(Map.of(
            ":prepare", s("PREPARE"),
            ":cancel", s("CANCELLED"),
            ":pid", s(command.getProductId()),
            ":sub", s(command.getOrderedSub()),
            ":idem", s(command.getIdempotencyKey()),
            ":now", n(now.toEpochMilli()),
            ":cr", s(cancelReason)
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 2) Reservation: HELD -> RELEASED (미만료)
    Update releaseReservation = Update.builder()
        .tableName(reservationTable)
        .key(Map.of("orderId", s(command.getId())))
        .updateExpression("SET #st = :released")
        .conditionExpression(
            "attribute_exists(#pk) "
                + "AND #st = :held "
                + "AND #expiresAt > :now "
                + "AND #pid = :pid "
                + "AND #sub = :sub "
                + "AND #idem = :idem")
        .expressionAttributeNames(Map.of(
            "#pk", "orderId",
            "#st", "status",
            "#expiresAt", "expiresAt",
            "#pid", "productId",
            "#sub", "orderedSub",
            "#idem", "idempotencyKey"
        ))
        .expressionAttributeValues(Map.of(
            ":held", s("HELD"),
            ":released", s("RELEASED"),
            ":now", n(now.toEpochMilli()),
            ":pid", s(command.getProductId()),
            ":sub", s(command.getOrderedSub()),
            ":idem", s(command.getIdempotencyKey())
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 3) Inventory: availableQty += qty
    Update incInventory = Update.builder()
        .tableName(inventoryTable)
        .key(Map.of("productId", s(command.getProductId())))
        .updateExpression("SET #avail = #avail + :q, #updatedAt = :now")
        .conditionExpression("attribute_exists(#pk)")
        .expressionAttributeNames(Map.of(
            "#pk", "productId",
            "#avail", "availableQty",
            "#updatedAt", "updatedAt"
        ))
        .expressionAttributeValues(Map.of(
            ":q", n(command.getQuantity()),
            ":now", n(now.toEpochMilli())
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    TransactWriteItemsRequest req = TransactWriteItemsRequest.builder()
        .transactItems(
            TransactWriteItem.builder().update(cancelOrder).build(),
            TransactWriteItem.builder().update(releaseReservation).build(),
            TransactWriteItem.builder().update(incInventory).build())
        .build();

    try {
      dynamoDb.transactWriteItems(req);

      return CancelTxnResult.builder()
          .orderId(command.getId())
          .productId(command.getProductId())
          .orderedSub(command.getOrderedSub())
          .orderStatus("CANCELLED")
          .duplicated(false)
          .build();

    } catch (TransactionCanceledException tce) {
      // 멱등 재시도(이미 취소 완료된 경우): cancel을 두 번 눌러도 "성공" 처리해주는 편이 실무적으로 편함
      Map<String, AttributeValue> order = getOrderOrNull(command.getId());
      Map<String, AttributeValue> res = getReservationOrNull(command.getId());

      if (order != null && res != null) {
        String orderStatus = getS(order, "status");
        String resStatus = getS(res, "status");

        boolean idemOk =
            command.getIdempotencyKey().equals(getS(order, "idempotencyKey"))
                && command.getIdempotencyKey().equals(getS(res, "idempotencyKey"));

        boolean subOk =
            command.getOrderedSub().equals(getS(order, "orderedSub"))
                && command.getOrderedSub().equals(getS(res, "orderedSub"));

        boolean pidOk =
            command.getProductId().equals(getS(order, "productId"))
                && command.getProductId().equals(getS(res, "productId"));

        if ("CANCELLED".equals(orderStatus) && "RELEASED".equals(resStatus) && idemOk && subOk && pidOk) {
          return CancelTxnResult.builder()
              .orderId(command.getId())
              .productId(command.getProductId())
              .orderedSub(command.getOrderedSub())
              .orderStatus("CANCELLED")
              .duplicated(true)
              .build();
        }
      }

      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public CancelTxnResult cancelPaidAsync(CancelPaidTxnCommand command) {
    Instant now = Instant.now(clock);
    String cr = (command.getCancelReason() == null || command.getCancelReason().isBlank())
        ? "OTHER" : command.getCancelReason();

    // 1) Order: (CONFIRM/PAID) -> CANCEL_PROCESSING (+ cancelReason, cancelledAt=요청시각)
    Update markCancelProcessing = Update.builder()
        .tableName(orderTable)
        .key(Map.of("id", s(command.getOrderId())))
        .updateExpression("SET #st = :cp, #updatedAt = :now, #cancelledAt = :now, #cancelReason = :cr")
        .conditionExpression(
            "attribute_exists(#id) "
                + "AND (#st = :confirm OR #st = :paid) "
                + "AND #pid = :pid AND #sub = :sub AND #idem = :idem")
        .expressionAttributeNames(Map.of(
            "#id", "id",
            "#st", "status",
            "#pid", "productId",
            "#sub", "orderedSub",
            "#idem", "idempotencyKey",
            "#updatedAt", "updatedAt",
            "#cancelledAt", "cancelledAt",
            "#cancelReason", "cancelReason"
        ))
        .expressionAttributeValues(Map.of(
            ":confirm", s("CONFIRM"),
            ":paid", s("PAID"),
            ":cp", s("CANCEL_PROCESSING"),
            ":pid", s(command.getProductId()),
            ":sub", s(command.getOrderedSub()),
            ":idem", s(command.getIdempotencyKey()),
            ":now", n(now.toEpochMilli()),
            ":cr", s(cr)
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 2) Payment: refundStatus -> REQUESTED (멱등: 이미 REQUESTED/PROCESSING/SUCCEEDED면 막거나 흡수)
    Update markRefundRequested = Update.builder()
        .tableName(paymentTable)
        .key(Map.of("id", s(command.getPaymentId())))
        .updateExpression("SET #rs = :req, #refundRequestedAt = :now, #refundReason = :cr")
        .conditionExpression(
            "attribute_exists(#id) "
                + "AND #paymentKey = :pk "
                + "AND (#rs = :none OR attribute_not_exists(#rs))") // 최초 요청만 허용(정책에 따라 완화 가능)
        .expressionAttributeNames(Map.of(
            "#id", "id",
            "#paymentKey", "paymentKeyId",    // 너희 payment pk/attr명에 맞춰 수정
            "#rs", "refundStatus",
            "#refundRequestedAt", "refundRequestedAt",
            "#refundReason", "refundReason"
        ))
        .expressionAttributeValues(Map.of(
            ":pk", s(command.getPaymentKey()),
            ":none", s("NONE"),
            ":req", s("REQUESTED"),
            ":now", n(now.toEpochMilli()),
            ":cr", s(cr)
        ))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 3) Outbox put: eventId=orderId (멱등)
    Put putOutbox = Put.builder()
        .tableName(refundOutboxTable)
        .item(Map.of(
            "eventId", s(command.getOrderId()),
            "type", s("REFUND_REQUESTED"),
            "orderId", s(command.getOrderId()),
            "paymentId", s(command.getPaymentId()),
            "paymentKey", s(command.getPaymentKey()),
            "amount", n(command.getAmount()),
            "cancelReason", s(cr),
            "createdAt", n(now.toEpochMilli())
        ))
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", "eventId"))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      dynamoDb.transactWriteItems(r -> r.transactItems(List.of(
          TransactWriteItem.builder().update(markCancelProcessing).build(),
          TransactWriteItem.builder().update(markRefundRequested).build(),
          TransactWriteItem.builder().put(putOutbox).build()
      )));
      return CancelTxnResult.builder()
          .orderId(command.getOrderId())
          .cancelledAt(now)
          .cancelReason(cr)
          .duplicated(false)
          .build();

    } catch (TransactionCanceledException e) {
      // 멱등 처리(이미 CANCEL_PROCESSING / 이미 REQUESTED / outbox 존재 등)
      // 여기서는 "이미 요청됨"이면 duplicated=true로 응답하는 식으로 처리 추천
      return CancelTxnResult.builder()
          .orderId(command.getOrderId())
          .cancelledAt(now)
          .cancelReason(cr)
          .duplicated(true)
          .build();
    }
  }

  private static String getS(Map<String, AttributeValue> m, String k) {
    AttributeValue v = m.get(k);
    if (v == null || v.s() == null) return null;
    return v.s();
  }

  private Map<String, AttributeValue> getReservationOrNull(String orderId) {
    var req = software.amazon.awssdk.services.dynamodb.model.GetItemRequest.builder()
        .tableName(reservationTable)
        .key(Map.of("orderId", s(orderId)))
        .consistentRead(true)
        .build();
    var resp = dynamoDb.getItem(req);
    if (!resp.hasItem() || resp.item().isEmpty()) return null;
    return resp.item();
  }

  // 기존 helper를 시그니처만 살짝 분리해 재사용
  private Map<String, AttributeValue> orderItemForPrepare(
      String orderId, String idemKey, String productId,
      long qty, String sub, Instant now,
      boolean useProfile, String recipientName,
      String recipientPhoneNumber, String recipientAddress, String shippingMemo) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put("id", s(orderId));
    m.put("idempotencyKey", s(idemKey));
    m.put("productId", s(productId));
    m.put("orderedSub", s(sub));
    m.put("quantity", n(qty));
    m.put("status", s("PREPARE"));
    m.put("createdAt", n(now.toEpochMilli()));
    m.put("updatedAt", n(now.toEpochMilli()));
    if (useProfile) {
      m.put("recipientName", s(recipientName));
      m.put("recipientPhoneNumber", s(recipientPhoneNumber));
      m.put("recipientAddress", s(recipientAddress));
    }
    m.put("shippingMemo", s(shippingMemo));
    m.put("isDeleted", bool(false));
    return m;
  }

  private Map<String, AttributeValue> reservationItemForHold(
      String orderId, String productId, long qty, String sub, String idemKey, Instant expiresAt) {
    Map<String, AttributeValue> m = new HashMap<>();
    m.put("orderId", s(orderId));
    m.put("productId", s(productId));
    m.put("quantity", n(qty));
    m.put("orderedSub", s(sub));
    m.put("idempotencyKey", s(idemKey));
    m.put("status", s("HELD"));
    m.put("expiresAt", n(expiresAt.toEpochMilli()));
    return m;
  }

  private Map<String, AttributeValue> getOrderOrNull(String orderId) {
    var req = software.amazon.awssdk.services.dynamodb.model.GetItemRequest.builder()
        .tableName(orderTable)
        .key(Map.of("id", s(orderId)))
        .consistentRead(true)
        .build();
    var resp = dynamoDb.getItem(req);
    if (!resp.hasItem() || resp.item().isEmpty()) return null;
    return resp.item();
  }

  private static AttributeValue s(String v) {
    return AttributeValue.builder().s(v).build();
  }
  private static AttributeValue n(long v) {
    return AttributeValue.builder().n(Long.toString(v)).build();
  }
  private static AttributeValue bool(boolean v) {
    return AttributeValue.builder().bool(v).build();
  }
  private static String addPrefixKey(String field){
    return "#"+field;
  }
}
