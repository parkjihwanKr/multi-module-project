package com.memecommerce.order.infra.repository;

import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.orderItemForPrepare;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.outboxItemForCancel;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.paymentConfirmedOutboxItem;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.prepareOutboxItem;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.toOrder;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.toPatchTxnResult;
import static com.memecommerce.order.infra.repository.OrderTxnDdbSupport.generateOutboxId;
import static com.memecommerce.order.infra.repository.OrderTxnDdbSupport.getS;
import static com.memecommerce.order.infra.repository.OrderTxnDdbSupport.isConditionalCheckFailed;
import static com.memecommerce.order.infra.repository.OrderTxnDdbSupport.isIdempotentPutConflict;
import static com.memecommerce.order.infra.repository.OrderTxnDdbSupport.n;
import static com.memecommerce.order.infra.repository.OrderTxnDdbSupport.s;
import static com.memecommerce.order.infra.repository.OrderTxnDdbSupport.validRefundPrefix;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.constants.OrderDdbConstants;
import com.memecommerce.order.infra.outbox.OrderOutbox;
import com.memecommerce.order.infra.outbox.OrderOutboxStatus;
import com.memecommerce.order.infra.outbox.OrderOutboxType;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.usecase.general.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class OrderTxnRepositoryImplV2 implements OrderTxnRepositoryV2 {

  private final DynamoDbClient dynamoDb;
  private final String orderTable;
  private final String orderOutboxTable;
  private final OrderValidator validator;

  public OrderTxnRepositoryImplV2(
      DynamoDbClient dynamoDb,
      String orderTable,
      String orderOutboxTable,
      OrderValidator validator) {

    // 1) 트랜잭션 Repository 실행에 필요한 DynamoDB Client를 검증한다.
    this.dynamoDb = OrderRepositorySupport.requireDynamoDbClient(dynamoDb);

    // 2) 주문 테이블과 주문 Outbox 테이블명을 검증한다.
    this.orderTable = OrderRepositorySupport.requireTable(orderTable);
    this.orderOutboxTable = OrderRepositorySupport.requireTable(orderOutboxTable);

    // 3) 트랜잭션 요청 검증기를 검증한다.
    if (validator == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    this.validator = validator;
  }

  @Override
  public void prepareNew(DraftPrepareCommand cmd, Instant now) {
    // 1) 신규 주문 준비 요청 값을 검증한다.
    validator.validatePrepare(cmd, now);

    // 2) 동일 주문 ID가 없을 때만 신규 주문을 생성한다.
    Put put = Put.builder()
        .tableName(orderTable)
        .item(orderItemForPrepare(cmd, now))
        .conditionExpression(OrderDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(OrderDdbConstants.NAME_PK, OrderDdbConstants.FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 3) 신규 주문 생성 트랜잭션을 실행한다.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().put(put).build())
          .build());

    } catch (ConditionalCheckFailedException | TransactionCanceledException tce) {
      // 4) 동일 주문이 이미 존재하거나 조건이 맞지 않으면 충돌로 처리한다.
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void prepareReuse(DraftPrepareCommand cmd, Instant now) {
    // 1) 기존 주문 재사용 요청 값을 검증한다.
    validator.validatePrepare(cmd, now);

    // 2) PAYMENT_PENDING 상태의 기존 주문만 배송 정보와 멱등키를 갱신한다.
    Update reuseUpdate = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbConstants.FIELD_ID, s(cmd.getCurrentOrderId())))
        .updateExpression(OrderDdbConstants.UPDATE_SET_PREPARE_REUSE)
        .conditionExpression(OrderDdbConstants.CONDITION_PREPARE_REUSE_ALLOWED)
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.FIELD_ID,
            OrderDdbConstants.NAME_ST, OrderDdbConstants.FIELD_STATUS,
            OrderDdbConstants.NAME_IDEMPOTENCY_KEY, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY,
            OrderDdbConstants.NAME_RECIPIENT_NAME, OrderDdbConstants.FIELD_RECIPIENT_NAME,
            OrderDdbConstants.NAME_RECIPIENT_PHONE, OrderDdbConstants.FIELD_RECIPIENT_PHONE_NUMBER,
            OrderDdbConstants.NAME_RECIPIENT_ADDRESS, OrderDdbConstants.FIELD_RECIPIENT_ADDRESS,
            OrderDdbConstants.NAME_SHIPPING_MEMO, OrderDdbConstants.FIELD_SHIPPING_MEMO,
            OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.FIELD_UPDATED_AT)))
        .expressionAttributeValues(withVersionValues(Map.of(
            OrderDdbConstants.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
            OrderDdbConstants.VALUE_IDEMPOTENCY_KEY, s(cmd.getIdempotencyKey()),
            OrderDdbConstants.VALUE_RECIPIENT_NAME, s(cmd.getRecipientName()),
            OrderDdbConstants.VALUE_RECIPIENT_PHONE, s(cmd.getRecipientPhoneNumber()),
            OrderDdbConstants.VALUE_RECIPIENT_ADDRESS, s(cmd.getRecipientAddress()),
            OrderDdbConstants.VALUE_SHIPPING_MEMO,
            s(cmd.getShippingMemo() == null ? OrderDdbConstants.EMPTY : cmd.getShippingMemo()),
            OrderDdbConstants.VALUE_NOW, n(now.toEpochMilli()))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 3) 기존 주문의 배송 정보와 수정 시간을 갱신한다.
      dynamoDb.updateItem(r -> r.tableName(orderTable)
          .key(Map.of(OrderDdbConstants.FIELD_ID, s(cmd.getCurrentOrderId())))
          .updateExpression(reuseUpdate.updateExpression())
          .conditionExpression(reuseUpdate.conditionExpression())
          .expressionAttributeNames(reuseUpdate.expressionAttributeNames())
          .expressionAttributeValues(reuseUpdate.expressionAttributeValues()));

    } catch (ConditionalCheckFailedException | TransactionCanceledException tce) {
      // 4) 주문 상태 또는 멱등 조건이 맞지 않으면 충돌로 처리한다.
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public PatchTxnResult patch(PatchTxnCommand cmd, Instant now) {
    // 1) 주문 결제 정보 Patch 요청 값을 검증한다.
    validator.validatePatch(cmd, now);

    // 2) DynamoDB 예약어 충돌 방지를 위해 필드명 매핑을 구성한다.
    Map<String, String> names = new HashMap<>();
    names.put(OrderDdbConstants.NAME_ID, OrderDdbConstants.FIELD_ID);
    names.put(OrderDdbConstants.NAME_ST, OrderDdbConstants.FIELD_STATUS);
    names.put(OrderDdbConstants.NAME_ORDERED_SUB, OrderDdbConstants.FIELD_ORDERED_SUB);
    names.put(OrderDdbConstants.NAME_IDEMPOTENCY_KEY, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY);
    names.put(OrderDdbConstants.NAME_PRODUCT_ID, OrderDdbConstants.FIELD_PRODUCT_ID);
    names.put(OrderDdbConstants.NAME_QUANTITY, OrderDdbConstants.FIELD_QUANTITY);
    names.put(OrderDdbConstants.NAME_PAYMENT_KEY, OrderDdbConstants.FIELD_PAYMENT_KEY);
    names.put(OrderDdbConstants.NAME_PAYMENT_PROVIDER, OrderDdbConstants.FIELD_PAYMENT_PROVIDER);
    names.put(OrderDdbConstants.NAME_PAYMENT_METHOD, OrderDdbConstants.FIELD_PAYMENT_METHOD);
    names.put(OrderDdbConstants.NAME_AMOUNT, OrderDdbConstants.FIELD_AMOUNT);
    names.put(OrderDdbConstants.NAME_CURRENCY, OrderDdbConstants.FIELD_CURRENCY);
    names.put(OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.FIELD_UPDATED_AT);
    names.put(OrderDdbConstants.NAME_VER, OrderDdbConstants.FIELD_VER);

    // 3) Patch 조건식과 갱신식에서 사용할 값을 구성한다.
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(OrderDdbConstants.VALUE_SUB, s(cmd.getOrderedSub()));
    values.put(OrderDdbConstants.VALUE_IDEMPOTENCY_KEY, s(cmd.getIdempotencyKey()));
    values.put(OrderDdbConstants.VALUE_PRODUCT_ID, s(cmd.getProductId()));
    values.put(OrderDdbConstants.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()));
    values.put(OrderDdbConstants.VALUE_PREPARE, s(OrderStatus.PREPARE.getCode()));
    values.put(OrderDdbConstants.VALUE_QUANTITY, n(cmd.getQuantity()));
    values.put(OrderDdbConstants.VALUE_PAYMENT_KEY, s(cmd.getPaymentKey()));
    values.put(
        OrderDdbConstants.VALUE_PAYMENT_PROVIDER,
        s(cmd.getPaymentProvider() == null ? OrderDdbConstants.EMPTY : cmd.getPaymentProvider()));
    values.put(
        OrderDdbConstants.VALUE_PAYMENT_METHOD,
        s(cmd.getPaymentMethod() == null ? OrderDdbConstants.EMPTY : cmd.getPaymentMethod()));
    values.put(OrderDdbConstants.VALUE_AMOUNT, n(cmd.getAmount()));
    values.put(
        OrderDdbConstants.VALUE_CURRENCY,
        s(cmd.getCurrency() == null ? OrderDdbConstants.EMPTY : cmd.getCurrency()));
    values.put(OrderDdbConstants.VALUE_NOW, n(now.toEpochMilli()));
    values.put(OrderDdbConstants.VALUE_INITIAL_VER, n(0L));
    values.put(OrderDdbConstants.VALUE_VER_INCREMENT, n(1L));
    if (cmd.getExpectedVer() != null) {
      values.put(OrderDdbConstants.VALUE_EXPECTED_VER, n(cmd.getExpectedVer()));
    }

    String patchCondition =
        cmd.getExpectedVer() == null
            ? OrderDdbConstants.CONDITION_PATCH_ALLOWED
            : OrderDdbConstants.CONDITION_PATCH_ALLOWED
                + " AND "
                + OrderDdbConstants.CONDITION_VERSION_MATCH;

    try {
      // 4) 주문자, 상품, 멱등키, 상태 조건이 맞을 때만 결제 정보를 Patch 한다.
      Map<String, AttributeValue> updated = dynamoDb.updateItem(r -> r
              .tableName(orderTable)
              .key(Map.of(OrderDdbConstants.FIELD_ID, s(cmd.getOrderId())))
              .updateExpression(OrderDdbConstants.UPDATE_SET_PATCH_PAYMENT)
              .conditionExpression(patchCondition)
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .returnValues(ReturnValue.ALL_NEW))
          .attributes();

      // 5) 변경된 주문 Item을 Patch 결과 객체로 변환한다.
      return toPatchTxnResult(updated);

    } catch (ConditionalCheckFailedException e) {
      // 6) 조건이 맞지 않으면 결제 정보 Patch 충돌로 처리한다.
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void prepareOverwrite(DraftPrepareCommand cmd, Instant now) {
    // 1) 주문 덮어쓰기 요청 값을 검증한다.
    validator.validatePrepare(cmd, now);

    // 2) 이전 PAYMENT_PENDING 주문을 CANCELLED 상태로 변경한다.
    Update cancelOld = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbConstants.FIELD_ID, s(cmd.getPrevOrderId())))
        .updateExpression(OrderDdbConstants.UPDATE_SET_PREPARE_OVERWRITE_CANCEL)
        .conditionExpression(OrderDdbConstants.CONDITION_PREPARE_OVERWRITE_ALLOWED)
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.FIELD_ID,
            OrderDdbConstants.NAME_ST, OrderDdbConstants.FIELD_STATUS,
            OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.FIELD_UPDATED_AT)))
        .expressionAttributeValues(withVersionValues(Map.of(
            OrderDdbConstants.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
            OrderDdbConstants.VALUE_CANCEL, s(OrderStatus.CANCELLED.getCode()),
            OrderDdbConstants.VALUE_NOW, n(now.toEpochMilli()))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 3) 신규 주문을 생성한다.
    Put putNew = Put.builder()
        .tableName(orderTable)
        .item(orderItemForPrepare(cmd, now))
        .conditionExpression(OrderDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(OrderDdbConstants.NAME_PK, OrderDdbConstants.FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 4) 이전 주문 취소와 신규 주문 생성을 하나의 트랜잭션으로 처리한다.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(cancelOld).build(),
              TransactWriteItem.builder().put(putNew).build())
          .build());

    } catch (TransactionCanceledException tce) {
      // 5) 이전 주문 상태 또는 신규 주문 중복 문제가 있으면 충돌로 처리한다.
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public Order cancel(CancelTxnCommand cmd, Instant now) {
    // 1) 주문 취소 요청 값을 검증한다.
    validator.validateCancel(cmd, now);

    // 2) 주문 취소 후속 처리를 위한 Outbox ID를 생성한다.
    String outboxId = OrderOutbox.cancelOutboxId(cmd.getId());

    // 3) 주문을 CANCELLED 상태로 변경하는 Update 요청을 구성한다.
    Map<String, AttributeValue> cancelValues = withVersionValues(Map.of(
        OrderDdbConstants.VALUE_SUB, s(cmd.getOrderedSub()),
        OrderDdbConstants.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
        OrderDdbConstants.VALUE_CANCELLED, s(OrderStatus.CANCELLED.getCode()),
        OrderDdbConstants.VALUE_IDEMPOTENCY_KEY, s(cmd.getIdempotencyKey()),
        OrderDdbConstants.VALUE_REASON, s(cmd.getReason()),
        OrderDdbConstants.VALUE_REASON_CODE,
        s(cmd.getReasonCode() == null ? OrderDdbConstants.EMPTY : cmd.getReasonCode()),
        OrderDdbConstants.VALUE_NOW, n(now.toEpochMilli())));
    String cancelCondition = OrderDdbConstants.CONDITION_CANCEL_ALLOWED;
    if (cmd.getExpectedVer() != null) {
      cancelValues.put(OrderDdbConstants.VALUE_EXPECTED_VER, n(cmd.getExpectedVer()));
      cancelCondition += " AND " + OrderDdbConstants.CONDITION_VERSION_MATCH;
    }

    Update updateOrder = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbConstants.FIELD_ID, s(cmd.getId())))
        .updateExpression(OrderDdbConstants.UPDATE_SET_CANCEL)
        .conditionExpression(cancelCondition)
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.FIELD_ID,
            OrderDdbConstants.NAME_ORDERED_SUB, OrderDdbConstants.FIELD_ORDERED_SUB,
            OrderDdbConstants.NAME_ST, OrderDdbConstants.FIELD_STATUS,
            OrderDdbConstants.NAME_IDEMPOTENCY_KEY, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY,
            OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.FIELD_UPDATED_AT,
            OrderDdbConstants.NAME_CANCELLED_AT, OrderDdbConstants.FIELD_CANCELLED_AT,
            OrderDdbConstants.NAME_CANCEL_REASON, OrderDdbConstants.FIELD_CANCEL_REASON,
            OrderDdbConstants.NAME_CANCEL_REASON_CODE, OrderDdbConstants.FIELD_CANCEL_REASON_CODE)))
        .expressionAttributeValues(cancelValues)
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 4) 주문 취소 후속 처리를 위한 Outbox Put 요청을 구성한다.
    Put putOutbox = Put.builder()
        .tableName(orderOutboxTable)
        .item(outboxItemForCancel(cmd, outboxId, now))
        .conditionExpression(OrderDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(
            OrderDdbConstants.NAME_PK,
            OrderDdbConstants.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 5) 주문 취소와 Outbox 생성을 하나의 트랜잭션으로 처리한다.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(updateOrder).build(),
              TransactWriteItem.builder().put(putOutbox).build())
          .build());

      // 6) 취소 처리된 주문 Item을 다시 조회한다.
      Map<String, AttributeValue> item = dynamoDb.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderDdbConstants.FIELD_ID, s(cmd.getId()))))
          .item();

      // 7) 조회한 주문 Item을 도메인 객체로 변환한다.
      return toOrder(item);

    } catch (TransactionCanceledException tce) {
      // 8) 트랜잭션 실패 시 현재 주문 상태를 조회해 실패 원인을 분류한다.
      Map<String, AttributeValue> orderItem = dynamoDb.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderDdbConstants.FIELD_ID, s(cmd.getId())))
              .projectionExpression(OrderDdbConstants.PROJECTION_STATUS_SUB_IDEMPOTENCY_KEY)
              .expressionAttributeNames(Map.of(
                  OrderDdbConstants.NAME_ST, OrderDdbConstants.FIELD_STATUS,
                  OrderDdbConstants.NAME_SUB, OrderDdbConstants.FIELD_ORDERED_SUB,
                  OrderDdbConstants.NAME_IDEMPOTENCY_KEY, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY)))
          .item();

      // 9) 주문이 존재하지 않으면 NOT_FOUND로 처리한다.
      if (orderItem == null || orderItem.isEmpty()) {
        throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
      }

      String storedSub = getS(orderItem.get(OrderDdbConstants.FIELD_ORDERED_SUB));
      String storedStatus = getS(orderItem.get(OrderDdbConstants.FIELD_STATUS));
      String storedIdem = getS(orderItem.get(OrderDdbConstants.FIELD_IDEMPOTENCY_KEY));

      // 10) 주문자가 다르면 주문자 불일치로 처리한다.
      if (storedSub != null && !storedSub.equals(cmd.getOrderedSub())) {
        throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
      }

      // 11) 취소 가능한 상태가 아니면 취소 불가 상태로 처리한다.
      if (!OrderStatus.PAYMENT_PENDING.getCode().equals(storedStatus)
          && !OrderStatus.CANCELLED.getCode().equals(storedStatus)) {
        throw new OrderCustomException(OrderExceptionCode.NOT_CANCELLABLE_STATUS);
      }

      // 12) 기존 멱등키와 요청 멱등키가 다르면 충돌로 처리한다.
      if (storedIdem != null && !storedIdem.equals(cmd.getIdempotencyKey())) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }

      // 13) 동일 취소 Outbox가 이미 존재하는지 확인한다.
      Map<String, AttributeValue> outboxItem = dynamoDb.getItem(g -> g
              .tableName(orderOutboxTable)
              .key(Map.of(OrderDdbConstants.OUTBOX_FIELD_ID, s(outboxId))))
          .item();

      if (outboxItem != null && !outboxItem.isEmpty()) {
        // 14) Outbox가 이미 있으면 멱등 성공으로 보고 현재 주문을 다시 조회한다.
        Map<String, AttributeValue> fullOrder = dynamoDb.getItem(g -> g
                .tableName(orderTable)
                .key(Map.of(OrderDdbConstants.FIELD_ID, s(cmd.getId()))))
            .item();
        return toOrder(fullOrder);
      }

      // 15) 그 외 트랜잭션 실패는 충돌로 처리한다.
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);

    } catch (Exception ex) {
      // 16) 분류하지 않은 예외는 상위로 그대로 전파한다.
      throw ex;
    }
  }

  @Override
  public void putPrepareOutboxRequested(PrepareOutboxCommand c, Instant now) {
    // 1) prepare 보상 Outbox 요청 값을 검증한다.
    validator.validateOutbox(c, now);

    // 2) prepare 보상 Outbox 저장 요청을 구성한다.
    Put put = Put.builder()
        .tableName(orderOutboxTable)
        .item(prepareOutboxItem(c, now))
        .conditionExpression(OrderDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 3) 동일 Outbox가 없을 때만 prepare 보상 Outbox를 저장한다.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().put(put).build())
          .build());

    } catch (TransactionCanceledException tce) {
      // 4) 동일 Outbox가 이미 있으면 멱등 성공으로 간주한다.
    }
  }

  @Override
  public void markOutboxPublished(String outboxId, Instant now) {
    // 1) PENDING Outbox를 PUBLISHED 상태로 변경하는 Update 요청을 구성한다.
    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of(OrderDdbConstants.OUTBOX_FIELD_ID, s(outboxId)))
        .updateExpression(OrderDdbConstants.UPDATE_SET_OUTBOX_PUBLISHED)
        .conditionExpression(OrderDdbConstants.CONDITION_OUTBOX_PENDING)
        .expressionAttributeNames(Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.OUTBOX_FIELD_ID,
            OrderDdbConstants.NAME_ST, OrderDdbConstants.OUTBOX_FIELD_STATUS,
            OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.OUTBOX_FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            OrderDdbConstants.VALUE_PENDING, s(OrderDdbConstants.OUTBOX_STATUS_PENDING),
            OrderDdbConstants.VALUE_PUBLISHED, s(OrderDdbConstants.OUTBOX_STATUS_PUBLISHED),
            OrderDdbConstants.VALUE_NOW, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 2) SQS publish 성공 이후 Outbox 상태를 PUBLISHED로 변경한다.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());

    } catch (TransactionCanceledException ignore) {
      // 3) 이미 상태가 변경된 Outbox는 중복 처리로 보고 무시한다.
    }
  }

  @Override
  public void markOutboxProcessing(String outboxId, Instant now) {
    // 1) PENDING Outbox를 PROCESSING 상태로 변경하는 Update 요청을 구성한다.
    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of(OrderDdbConstants.OUTBOX_FIELD_ID, s(outboxId)))
        .updateExpression(OrderDdbConstants.UPDATE_SET_OUTBOX_PROCESSING)
        .conditionExpression(OrderDdbConstants.CONDITION_OUTBOX_PENDING)
        .expressionAttributeNames(Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.OUTBOX_FIELD_ID,
            OrderDdbConstants.NAME_ST, OrderDdbConstants.OUTBOX_FIELD_STATUS,
            OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.OUTBOX_FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            OrderDdbConstants.VALUE_PENDING, s(OrderDdbConstants.OUTBOX_STATUS_PENDING),
            OrderDdbConstants.VALUE_PROCESSING, s(OrderDdbConstants.OUTBOX_STATUS_PROCESSING),
            OrderDdbConstants.VALUE_NOW, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 2) Outbox 소비 시작 시 PROCESSING 상태로 변경한다.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());

    } catch (TransactionCanceledException ignore) {
      // 3) 이미 다른 소비자가 처리 중이면 중복 처리로 보고 무시한다.
    }
  }

  @Override
  public void markOutboxDone(String outboxId, Instant now) {
    // 1) Outbox를 DONE 상태로 변경하는 Update 요청을 구성한다.
    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of(OrderDdbConstants.OUTBOX_FIELD_ID, s(outboxId)))
        .updateExpression(OrderDdbConstants.UPDATE_SET_OUTBOX_DONE)
        .conditionExpression(OrderDdbConstants.CONDITION_OUTBOX_DONE_ALLOWED)
        .expressionAttributeNames(Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.OUTBOX_FIELD_ID,
            OrderDdbConstants.NAME_ST, OrderDdbConstants.OUTBOX_FIELD_STATUS,
            OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.OUTBOX_FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            OrderDdbConstants.VALUE_PENDING, s(OrderOutboxStatus.PENDING.getCode()),
            OrderDdbConstants.VALUE_PUBLISHED, s(OrderOutboxStatus.PUBLISHED.getCode()),
            OrderDdbConstants.VALUE_PROCESSING, s(OrderOutboxStatus.PROCESSING.getCode()),
            OrderDdbConstants.VALUE_DONE, s(OrderOutboxStatus.DONE.getCode()),
            OrderDdbConstants.VALUE_NOW, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 2) 처리 완료된 Outbox를 DONE 상태로 변경한다.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());

    } catch (TransactionCanceledException ignore) {
      // 3) 이미 완료되었거나 다른 소비자가 처리한 경우 중복 처리로 보고 무시한다.
    }
  }

  @Override
  public void markOutboxDone(String orderId, String refundIdemKey, String outboxId, Instant now) {
    // 1) 환불 처리 완료 시 주문을 REFUNDED 상태로 변경하는 Update 요청을 구성한다.
    Update updOrder = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbConstants.FIELD_ID, s(orderId)))
        .updateExpression(OrderDdbConstants.UPDATE_SET_REFUND_DONE)
        .conditionExpression(OrderDdbConstants.CONDITION_REFUND_MARK_DONE_ORDER_ALLOWED)
        .expressionAttributeNames(
            withVersionName(Map.of(
                OrderDdbConstants.NAME_ID, OrderDdbConstants.FIELD_ID,
                OrderDdbConstants.NAME_ST, OrderDdbConstants.FIELD_STATUS,
                OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.FIELD_UPDATED_AT,
                OrderDdbConstants.NAME_IDEMPOTENCY_KEY, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY)))
        .expressionAttributeValues(withVersionValues(Map.of(
            OrderDdbConstants.VALUE_REFUNDING, s(OrderStatus.REFUNDING.getCode()),
            OrderDdbConstants.VALUE_REFUNDED, s(OrderStatus.REFUNDED.getCode()),
            OrderDdbConstants.VALUE_IDEMPOTENCY_KEY, s(refundIdemKey),
            OrderDdbConstants.VALUE_NOW, n(now.toEpochMilli()))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 2) 환불 Outbox를 DONE 상태로 변경하는 Update 요청을 구성한다.
    Update updOutbox = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of(OrderDdbConstants.OUTBOX_FIELD_ID, s(outboxId)))
        .updateExpression(OrderDdbConstants.UPDATE_SET_OUTBOX_DONE)
        .conditionExpression(OrderDdbConstants.CONDITION_OUTBOX_DONE_FROM_PROCESSING_OR_PENDING)
        .expressionAttributeNames(Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.OUTBOX_FIELD_ID,
            OrderDdbConstants.NAME_ST, OrderDdbConstants.OUTBOX_FIELD_STATUS,
            OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.OUTBOX_FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            OrderDdbConstants.VALUE_PENDING, s(OrderOutboxStatus.PENDING.getCode()),
            OrderDdbConstants.VALUE_PROCESSING, s(OrderOutboxStatus.PROCESSING.getCode()),
            OrderDdbConstants.VALUE_DONE, s(OrderOutboxStatus.DONE.getCode()),
            OrderDdbConstants.VALUE_NOW, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 3) 주문 REFUNDED 변경과 Outbox DONE 처리를 하나의 트랜잭션으로 실행한다.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(updOrder).build(),
              TransactWriteItem.builder().update(updOutbox).build())
          .build());
      return;

    } catch (TransactionCanceledException tce) {
      // 4) 주문 조건 실패와 Outbox 조건 실패 여부를 분리해 확인한다.
      boolean orderCondFailed = false;
      boolean outboxCondFailed = false;

      Map<String, AttributeValue> oldOrder = null;
      Map<String, AttributeValue> oldOutbox = null;

      var reasons = tce.cancellationReasons();
      if (reasons != null && reasons.size() >= 2) {
        var r0 = reasons.get(0);
        var r1 = reasons.get(1);

        // 5) 주문 Update 조건 실패 여부를 확인한다.
        if (r0 != null
            && isConditionalCheckFailed(r0.code())) {
          orderCondFailed = true;
          oldOrder = r0.item();
        }

        // 6) Outbox Update 조건 실패 여부를 확인한다.
        if (r1 != null
            && isConditionalCheckFailed(r1.code())) {
          outboxCondFailed = true;
          oldOutbox = r1.item();
        }

        // 7) 조건 실패가 아닌 트랜잭션 실패는 원본 예외를 전파한다.
        if ((r0 != null && r0.code() != null
            && !isConditionalCheckFailed(r0.code()))
            || (r1 != null && r1.code() != null
            && !isConditionalCheckFailed(r1.code()))) {
          throw tce;
        }
      } else {
        throw tce;
      }

      // 8) 이전 주문 상태가 없으면 현재 주문을 직접 조회한다.
      if (oldOrder == null) {
        oldOrder = dynamoDb.getItem(b -> b
            .tableName(orderTable)
            .key(Map.of(OrderDdbConstants.FIELD_ID, s(orderId)))
            .projectionExpression(OrderDdbConstants.PROJECTION_STATUS_IDEMPOTENCY_KEY)
            .expressionAttributeNames(Map.of(
                OrderDdbConstants.NAME_ST, OrderDdbConstants.FIELD_STATUS,
                OrderDdbConstants.NAME_IDEMPOTENCY_KEY, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY))
            .consistentRead(true)
        ).item();
      }

      // 9) 주문이 존재하지 않으면 원본 트랜잭션 예외를 전파한다.
      if (oldOrder == null || oldOrder.isEmpty()) {
        throw tce;
      }

      String st = getS(oldOrder, OrderDdbConstants.FIELD_STATUS);
      String idem = getS(oldOrder, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY);

      // 10) 주문이 이미 REFUNDED이고 같은 멱등키이면 멱등 성공 후보로 판단한다.
      boolean orderAlreadyRefunded =
          OrderStatus.REFUNDED.getCode().equals(st) && refundIdemKey.equals(idem);

      // 11) 이전 Outbox 상태가 없으면 현재 Outbox를 직접 조회한다.
      if (oldOutbox == null) {
        oldOutbox = dynamoDb.getItem(b -> b
            .tableName(orderOutboxTable)
            .key(Map.of(OrderDdbConstants.OUTBOX_FIELD_ID, s(outboxId)))
            .projectionExpression(OrderDdbConstants.PROJECTION_STATUS)
            .expressionAttributeNames(Map.of(
                OrderDdbConstants.NAME_ST, OrderDdbConstants.OUTBOX_FIELD_STATUS))
            .consistentRead(true)
        ).item();
      }

      // 12) Outbox가 이미 DONE 상태인지 확인한다.
      boolean outboxAlreadyDone = false;
      if (oldOutbox != null && !oldOutbox.isEmpty()) {
        String outboxSt = getS(oldOutbox, OrderDdbConstants.OUTBOX_FIELD_STATUS);
        outboxAlreadyDone = OrderOutboxStatus.DONE.getCode().equals(outboxSt);
      }

      // 13) 주문 또는 Outbox가 이미 완료 상태이면 멱등 성공으로 처리한다.
      if ((orderCondFailed && orderAlreadyRefunded) || (outboxCondFailed && outboxAlreadyDone)) {
        return;
      }

      // 14) 주문 조건 실패가 멱등 성공이 아니면 환불 불가 상태 또는 충돌로 처리한다.
      if (orderCondFailed) {
        if (!refundIdemKey.equals(idem)) {
          throw new OrderCustomException(OrderExceptionCode.CONFLICT);
        }
        throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);
      }

      // 15) Outbox 조건 실패가 멱등 성공이 아니면 충돌로 처리한다.
      if (outboxCondFailed && !outboxAlreadyDone) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }

      // 16) 그 외 실패는 충돌로 처리한다.
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void markOutboxFailed(String outboxId, String lastError, Instant now) {
    // 1) Outbox를 FAILED 상태로 변경하는 Update 요청을 구성한다.
    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of(OrderDdbConstants.OUTBOX_FIELD_ID, s(outboxId)))
        .updateExpression(OrderDdbConstants.UPDATE_SET_OUTBOX_FAILED)
        .conditionExpression(OrderDdbConstants.CONDITION_ATTRIBUTE_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.OUTBOX_FIELD_ID,
            OrderDdbConstants.NAME_ST, OrderDdbConstants.OUTBOX_FIELD_STATUS,
            OrderDdbConstants.NAME_LAST_ERROR, OrderDdbConstants.OUTBOX_FIELD_LAST_ERROR,
            OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.OUTBOX_FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            OrderDdbConstants.VALUE_FAILED, s(OrderDdbConstants.OUTBOX_STATUS_FAILED),
            OrderDdbConstants.VALUE_ERROR,
            s(lastError == null ? OrderDdbConstants.EMPTY : lastError),
            OrderDdbConstants.VALUE_NOW, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 2) 처리 실패한 Outbox에 실패 상태와 실패 사유를 기록한다.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());

    } catch (TransactionCanceledException ignore) {
      // 3) 실패 기록 중 조건 불일치가 발생해도 재처리 루프를 막기 위해 무시한다.
    }
  }

  @Override
  public boolean tryMarkOutboxProcessing(String outboxId, Instant now) {
    try {
      // 1) PENDING/PUBLISHED/FAILED 상태의 Outbox를 PROCESSING으로 선점한다.
      dynamoDb.updateItem(r -> r
          .tableName(orderOutboxTable)
          .key(Map.of(OrderDdbConstants.OUTBOX_FIELD_ID, s(outboxId)))
          .updateExpression(OrderDdbConstants.UPDATE_SET_OUTBOX_PROCESSING)
          .conditionExpression(OrderDdbConstants.CONDITION_OUTBOX_RETRY_PROCESSING_ALLOWED)
          .expressionAttributeNames(Map.of(
              OrderDdbConstants.NAME_ID, OrderDdbConstants.OUTBOX_FIELD_ID,
              OrderDdbConstants.NAME_ST, OrderDdbConstants.OUTBOX_FIELD_STATUS,
              OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.OUTBOX_FIELD_UPDATED_AT
          ))
          .expressionAttributeValues(Map.of(
              OrderDdbConstants.VALUE_PENDING, s(OrderDdbConstants.OUTBOX_STATUS_PENDING),
              OrderDdbConstants.VALUE_PUBLISHED, s(OrderDdbConstants.OUTBOX_STATUS_PUBLISHED),
              OrderDdbConstants.VALUE_FAILED, s(OrderDdbConstants.OUTBOX_STATUS_FAILED),
              OrderDdbConstants.VALUE_PROCESSING, s(OrderDdbConstants.OUTBOX_STATUS_PROCESSING),
              OrderDdbConstants.VALUE_NOW, n(now.toEpochMilli())
          ))
      );

      // 2) Outbox 선점에 성공하면 true를 반환한다.
      return true;

    } catch (ConditionalCheckFailedException e) {
      // 3) 이미 다른 소비자가 선점했거나 처리 불가능한 상태이면 false를 반환한다.
      return false;
    }
  }

  @Override
  public void refundSync(RefundSyncOrderCommand cmd, Instant now) {
    // 1) 환불 요청 값을 검증한다.
    validator.validateRefund(cmd, now);

    // 2) 환불 멱등키 prefix를 검증한다.
    validRefundPrefix(cmd.getIdempotencyKey());

    // 3) 환불 요청 Outbox ID와 초기 상태를 구성한다.
    final String outboxId = generateOutboxId(
        OrderOutboxType.TYPE_REFUND_REQUESTED.getCode(), cmd.getOrderId());
    final String outboxPending = OrderOutboxStatus.PENDING.getCode();

    // 4) 주문을 REFUNDING 상태로 변경하는 Update 요청을 구성한다.
    Map<String, AttributeValue> refundValues = withVersionValues(Map.of(
        OrderDdbConstants.VALUE_REFUNDING, s(OrderStatus.REFUNDING.getCode()),
        OrderDdbConstants.VALUE_SHIPPING, s(OrderStatus.SHIPPING.getCode()),
        OrderDdbConstants.VALUE_PAID, s(OrderStatus.PAID.getCode()),
        OrderDdbConstants.VALUE_CANCEL_CODE, s(cmd.getReasonCode()),
        OrderDdbConstants.VALUE_NOW, n(now.toEpochMilli()),
        OrderDdbConstants.VALUE_IDEMPOTENCY_KEY, s(cmd.getIdempotencyKey())));
    String refundCondition = OrderDdbConstants.CONDITION_REFUND_SYNC_ORDER_ALLOWED;
    if (cmd.getExpectedVer() != null) {
      refundValues.put(OrderDdbConstants.VALUE_EXPECTED_VER, n(cmd.getExpectedVer()));
      refundCondition += " AND " + OrderDdbConstants.CONDITION_VERSION_MATCH;
    }

    Update updateOrder = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbConstants.FIELD_ID, s(cmd.getOrderId())))
        .updateExpression(OrderDdbConstants.UPDATE_SET_REFUND_SYNC)
        .conditionExpression(refundCondition)
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.FIELD_ID,
            OrderDdbConstants.NAME_STATUS, OrderDdbConstants.FIELD_STATUS,
            OrderDdbConstants.NAME_CANCELLED_AT, OrderDdbConstants.FIELD_CANCELLED_AT,
            OrderDdbConstants.NAME_CANCEL_CODE, OrderDdbConstants.FIELD_CANCEL_CODE,
            OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.FIELD_UPDATED_AT,
            OrderDdbConstants.NAME_IDEMPOTENCY_KEY, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY)))
        .expressionAttributeValues(refundValues)
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 5) 환불 후속 처리를 위한 Outbox Put 요청을 구성한다.
    Put putOrderOutbox = Put.builder()
        .tableName(orderOutboxTable)
        .item(Map.of(
            OrderDdbConstants.OUTBOX_FIELD_ID, s(outboxId),
            OrderDdbConstants.OUTBOX_FIELD_ORDER_ID, s(cmd.getOrderId()),
            OrderDdbConstants.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(cmd.getIdempotencyKey()),
            OrderDdbConstants.OUTBOX_FIELD_PRODUCT_ID, s(cmd.getProductId()),
            OrderDdbConstants.OUTBOX_FIELD_ORDERED_SUB, s(cmd.getSub()),
            OrderDdbConstants.OUTBOX_FIELD_TYPE, s(OrderOutboxType.TYPE_REFUND_REQUESTED.getCode()),
            OrderDdbConstants.OUTBOX_FIELD_STATUS, s(outboxPending),
            OrderDdbConstants.OUTBOX_FIELD_RETRY_COUNT, n(0),
            OrderDdbConstants.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()),
            OrderDdbConstants.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli())
        ))
        .conditionExpression(OrderDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 6) 주문 REFUNDING 변경과 환불 Outbox 생성을 하나의 트랜잭션으로 처리한다.
      dynamoDb.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(updateOrder).build(),
                  TransactWriteItem.builder().put(putOrderOutbox).build()
              )
              .build()
      );
      return;

    } catch (TransactionCanceledException tce) {
      // 7) 주문 조건 실패와 Outbox 중복 여부를 분리해 확인한다.
      boolean outboxAlreadyExists = false;
      boolean orderConditionFailed = false;
      Map<String, AttributeValue> oldOrder = null;

      var reasons = tce.cancellationReasons();
      if (reasons != null && reasons.size() >= 2) {
        var r0 = reasons.get(0);
        var r1 = reasons.get(1);

        // 8) 주문 Update 조건 실패 여부를 확인한다.
        if (isConditionalCheckFailed(r0.code())) {
          orderConditionFailed = true;
          oldOrder = r0.item();
        }

        // 9) Outbox Put 조건 실패 여부를 확인한다.
        if (isConditionalCheckFailed(r1.code())) {
          outboxAlreadyExists = true;
        }
      }

      if (outboxAlreadyExists) {
        // 10) Outbox가 이미 있으면 현재 주문 상태를 조회해 멱등 여부를 판단한다.
        if (oldOrder == null) {
          oldOrder = dynamoDb.getItem(b -> b
              .tableName(orderTable)
              .key(Map.of(OrderDdbConstants.FIELD_ID, s(cmd.getOrderId())))
              .consistentRead(true)
          ).item();
        }

        String status = getS(oldOrder, OrderDdbConstants.FIELD_STATUS);

        // 11) 기존 환불 요청과 멱등키가 다르면 충돌로 처리한다.
        if ((OrderStatus.REFUNDING.getCode().equals(status)
            || OrderStatus.REFUNDED.getCode().equals(status))
            && !cmd.getIdempotencyKey().equals(
            getS(oldOrder, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY))) {
          throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
        }

        // 12) 이미 환불 진행 또는 완료 상태이면 멱등 성공으로 처리한다.
        if (OrderStatus.REFUNDING.getCode().equals(status)
            || OrderStatus.REFUNDED.getCode().equals(status)) {
          return;
        }

        throw tce;
      }

      if (orderConditionFailed) {
        // 13) 주문 조건 실패 시 현재 주문을 조회해 상태를 확인한다.
        if (oldOrder == null) {
          oldOrder = dynamoDb.getItem(b -> b
              .tableName(orderTable)
              .key(Map.of(OrderDdbConstants.FIELD_ID, s(cmd.getOrderId())))
              .consistentRead(true)
          ).item();
        }

        // 14) 주문이 존재하지 않으면 NOT_FOUND로 처리한다.
        if (oldOrder == null || oldOrder.isEmpty()) {
          throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
        }

        String status = getS(oldOrder, OrderDdbConstants.FIELD_STATUS);

        // 15) 이미 환불 진행 또는 완료 상태이면 멱등키 검증 후 성공 처리한다.
        if (OrderStatus.REFUNDING.getCode().equals(status)
            || OrderStatus.REFUNDED.getCode().equals(status)) {
          assertSameRefundIdempotencyKey(oldOrder, cmd);
          return;
        }

        // 16) 환불 가능한 상태가 아니면 환불 불가 상태로 처리한다.
        throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);
      }

      // 17) 그 외 트랜잭션 실패는 원본 예외를 전파한다.
      throw tce;
    }
  }

  @Override
  public void putOutboxRequested(PatchTxnCommand command, Instant now) {
    // 1) 결제 확정 Outbox 요청 값을 검증한다.
    validator.validatePaymentConfirmedOutbox(command, now);

    // 2) 결제 확정 후속 처리를 위한 Outbox Put 요청을 구성한다.
    Put put = Put.builder()
        .tableName(orderOutboxTable)
        .item(paymentConfirmedOutboxItem(command, now))
        .conditionExpression(OrderDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 3) 동일 Outbox가 없을 때만 결제 확정 Outbox를 저장한다.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().put(put).build())
          .build());

    } catch (TransactionCanceledException tce) {
      // 4) 동일 Outbox 생성 충돌이면 멱등 성공으로 처리한다.
      if (isIdempotentPutConflict(tce)) {
        return;
      }

      // 5) 멱등 충돌이 아니면 원본 예외를 전파한다.
      throw tce;
    }
  }

  private static void assertSameRefundIdempotencyKey(
      Map<String, AttributeValue> oldOrder, RefundSyncOrderCommand cmd) {
    // 1) 기존 주문의 환불 멱등키를 조회한다.
    String idempotencyKey = getS(oldOrder, OrderDdbConstants.FIELD_IDEMPOTENCY_KEY);

    // 2) 요청 멱등키와 기존 멱등키가 다르면 멱등키 불일치로 처리한다.
    if (!cmd.getIdempotencyKey().equals(idempotencyKey)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
    }
  }

  private static Map<String, String> withVersionName(Map<String, String> names) {
    Map<String, String> copy = new HashMap<>(names);
    copy.put(OrderDdbConstants.NAME_VER, OrderDdbConstants.FIELD_VER);
    return copy;
  }

  private static Map<String, AttributeValue> withVersionValues(
      Map<String, AttributeValue> values) {
    Map<String, AttributeValue> copy = new HashMap<>(values);
    copy.put(OrderDdbConstants.VALUE_INITIAL_VER, n(0L));
    copy.put(OrderDdbConstants.VALUE_VER_INCREMENT, n(1L));
    return copy;
  }
}
