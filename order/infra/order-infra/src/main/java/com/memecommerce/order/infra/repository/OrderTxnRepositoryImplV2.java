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
import com.memecommerce.order.infra.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.constants.OrderDdbSchema;
import com.memecommerce.order.infra.constants.OrderDdbTokens;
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

    // 1) ?몃옖??뀡 Repository ?ㅽ뻾???꾩슂??DynamoDB Client瑜?寃利앺븳??
    this.dynamoDb = OrderRepositorySupport.requireDynamoDbClient(dynamoDb);

    // 2) 二쇰Ц ?뚯씠釉붽낵 二쇰Ц Outbox ?뚯씠釉붾챸??寃利앺븳??
    this.orderTable = OrderRepositorySupport.requireTable(orderTable);
    this.orderOutboxTable = OrderRepositorySupport.requireTable(orderOutboxTable);

    // 3) ?몃옖??뀡 ?붿껌 寃利앷린瑜?寃利앺븳??
    if (validator == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    this.validator = validator;
  }

  @Override
  public void prepareNew(DraftPrepareCommand cmd, Instant now) {
    // 1) ?좉퇋 二쇰Ц 以鍮??붿껌 媛믪쓣 寃利앺븳??
    validator.validatePrepare(cmd, now);

    // 2) ?숈씪 二쇰Ц ID媛 ?놁쓣 ?뚮쭔 ?좉퇋 二쇰Ц???앹꽦?쒕떎.
    Put put = Put.builder()
        .tableName(orderTable)
        .item(orderItemForPrepare(cmd, now))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_PK, OrderDdbSchema.FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 3) ?좉퇋 二쇰Ц ?앹꽦 ?몃옖??뀡???ㅽ뻾?쒕떎.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().put(put).build())
          .build());

    } catch (ConditionalCheckFailedException | TransactionCanceledException tce) {
      // 4) ?숈씪 二쇰Ц???대? 議댁옱?섍굅??議곌굔??留욎? ?딆쑝硫?異⑸룎濡?泥섎━?쒕떎.
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void prepareReuse(DraftPrepareCommand cmd, Instant now) {
    // 1) 湲곗〈 二쇰Ц ?ъ궗???붿껌 媛믪쓣 寃利앺븳??
    validator.validatePrepare(cmd, now);

    // 2) PAYMENT_PENDING ?곹깭??湲곗〈 二쇰Ц留?諛곗넚 ?뺣낫? 硫깅벑?ㅻ? 媛깆떊?쒕떎.
    Update reuseUpdate = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getCurrentOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_PREPARE_REUSE)
        .conditionExpression(OrderDdbExpressions.CONDITION_PREPARE_REUSE_ALLOWED)
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
            OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
            OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
            OrderDdbTokens.NAME_RECIPIENT_NAME, OrderDdbSchema.FIELD_RECIPIENT_NAME,
            OrderDdbTokens.NAME_RECIPIENT_PHONE, OrderDdbSchema.FIELD_RECIPIENT_PHONE_NUMBER,
            OrderDdbTokens.NAME_RECIPIENT_ADDRESS, OrderDdbSchema.FIELD_RECIPIENT_ADDRESS,
            OrderDdbTokens.NAME_SHIPPING_MEMO, OrderDdbSchema.FIELD_SHIPPING_MEMO,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT)))
        .expressionAttributeValues(withVersionValues(Map.of(
            OrderDdbTokens.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
            OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(cmd.getIdempotencyKey()),
            OrderDdbTokens.VALUE_RECIPIENT_NAME, s(cmd.getRecipientName()),
            OrderDdbTokens.VALUE_RECIPIENT_PHONE, s(cmd.getRecipientPhoneNumber()),
            OrderDdbTokens.VALUE_RECIPIENT_ADDRESS, s(cmd.getRecipientAddress()),
            OrderDdbTokens.VALUE_SHIPPING_MEMO,
            s(cmd.getShippingMemo() == null ? OrderDdbSchema.EMPTY : cmd.getShippingMemo()),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 3) 湲곗〈 二쇰Ц??諛곗넚 ?뺣낫? ?섏젙 ?쒓컙??媛깆떊?쒕떎.
      dynamoDb.updateItem(r -> r.tableName(orderTable)
          .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getCurrentOrderId())))
          .updateExpression(reuseUpdate.updateExpression())
          .conditionExpression(reuseUpdate.conditionExpression())
          .expressionAttributeNames(reuseUpdate.expressionAttributeNames())
          .expressionAttributeValues(reuseUpdate.expressionAttributeValues()));

    } catch (ConditionalCheckFailedException | TransactionCanceledException tce) {
      // 4) 二쇰Ц ?곹깭 ?먮뒗 硫깅벑 議곌굔??留욎? ?딆쑝硫?異⑸룎濡?泥섎━?쒕떎.
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public PatchTxnResult patch(PatchTxnCommand cmd, Instant now) {
    // 1) 二쇰Ц 寃곗젣 ?뺣낫 Patch ?붿껌 媛믪쓣 寃利앺븳??
    validator.validatePatch(cmd, now);

    // 2) DynamoDB ?덉빟??異⑸룎 諛⑹?瑜??꾪빐 ?꾨뱶紐?留ㅽ븨??援ъ꽦?쒕떎.
    Map<String, String> names = new HashMap<>();
    names.put(OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID);
    names.put(OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS);
    names.put(OrderDdbTokens.NAME_ORDERED_SUB, OrderDdbSchema.FIELD_ORDERED_SUB);
    names.put(OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY);
    names.put(OrderDdbTokens.NAME_TARGET_ID, OrderDdbSchema.FIELD_TARGET_ID);
    names.put(OrderDdbTokens.NAME_QUANTITY, OrderDdbSchema.FIELD_QUANTITY);
    names.put(OrderDdbTokens.NAME_PAYMENT_KEY, OrderDdbSchema.FIELD_PAYMENT_KEY);
    names.put(OrderDdbTokens.NAME_PAYMENT_PROVIDER, OrderDdbSchema.FIELD_PAYMENT_PROVIDER);
    names.put(OrderDdbTokens.NAME_PAYMENT_METHOD, OrderDdbSchema.FIELD_PAYMENT_METHOD);
    names.put(OrderDdbTokens.NAME_AMOUNT, OrderDdbSchema.FIELD_AMOUNT);
    names.put(OrderDdbTokens.NAME_CURRENCY, OrderDdbSchema.FIELD_CURRENCY);
    names.put(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT);
    names.put(OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER);

    // 3) Patch 議곌굔?앷낵 媛깆떊?앹뿉???ъ슜??媛믪쓣 援ъ꽦?쒕떎.
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(OrderDdbTokens.VALUE_SUB, s(cmd.getOrderedSub()));
    values.put(OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(cmd.getIdempotencyKey()));
    values.put(OrderDdbTokens.VALUE_TARGET_ID, s(cmd.getProductId()));
    values.put(OrderDdbTokens.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()));
    values.put(OrderDdbTokens.VALUE_PREPARE, s(OrderStatus.PREPARE.getCode()));
    values.put(OrderDdbTokens.VALUE_QUANTITY, n(cmd.getQuantity()));
    values.put(OrderDdbTokens.VALUE_PAYMENT_KEY, s(cmd.getPaymentKey()));
    values.put(
        OrderDdbTokens.VALUE_PAYMENT_PROVIDER,
        s(cmd.getPaymentProvider() == null ? OrderDdbSchema.EMPTY : cmd.getPaymentProvider()));
    values.put(
        OrderDdbTokens.VALUE_PAYMENT_METHOD,
        s(cmd.getPaymentMethod() == null ? OrderDdbSchema.EMPTY : cmd.getPaymentMethod()));
    values.put(OrderDdbTokens.VALUE_AMOUNT, n(cmd.getAmount()));
    values.put(
        OrderDdbTokens.VALUE_CURRENCY,
        s(cmd.getCurrency() == null ? OrderDdbSchema.EMPTY : cmd.getCurrency()));
    values.put(OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()));
    values.put(OrderDdbTokens.VALUE_INITIAL_VER, n(0L));
    values.put(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L));
    if (cmd.getExpectedVer() != null) {
      values.put(OrderDdbTokens.VALUE_EXPECTED_VER, n(cmd.getExpectedVer()));
    }

    String patchCondition =
        cmd.getExpectedVer() == null
            ? OrderDdbExpressions.CONDITION_PATCH_ALLOWED
            : OrderDdbExpressions.CONDITION_PATCH_ALLOWED
                + " AND "
                + OrderDdbExpressions.CONDITION_VERSION_MATCH;

    try {
      // 4) 二쇰Ц?? ?곹뭹, 硫깅벑?? ?곹깭 議곌굔??留욎쓣 ?뚮쭔 寃곗젣 ?뺣낫瑜?Patch ?쒕떎.
      Map<String, AttributeValue> updated = dynamoDb.updateItem(r -> r
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getOrderId())))
              .updateExpression(OrderDdbExpressions.UPDATE_SET_PATCH_PAYMENT)
              .conditionExpression(patchCondition)
              .expressionAttributeNames(names)
              .expressionAttributeValues(values)
              .returnValues(ReturnValue.ALL_NEW))
          .attributes();

      // 5) 蹂寃쎈맂 二쇰Ц Item??Patch 寃곌낵 媛앹껜濡?蹂?섑븳??
      return toPatchTxnResult(updated);

    } catch (ConditionalCheckFailedException e) {
      // 6) 議곌굔??留욎? ?딆쑝硫?寃곗젣 ?뺣낫 Patch 異⑸룎濡?泥섎━?쒕떎.
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void prepareOverwrite(DraftPrepareCommand cmd, Instant now) {
    // 1) 二쇰Ц ??뼱?곌린 ?붿껌 媛믪쓣 寃利앺븳??
    validator.validatePrepare(cmd, now);

    // 2) ?댁쟾 PAYMENT_PENDING 二쇰Ц??CANCELLED ?곹깭濡?蹂寃쏀븳??
    Update cancelOld = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getPrevOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_PREPARE_OVERWRITE_CANCEL)
        .conditionExpression(OrderDdbExpressions.CONDITION_PREPARE_OVERWRITE_ALLOWED)
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
            OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT)))
        .expressionAttributeValues(withVersionValues(Map.of(
            OrderDdbTokens.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
            OrderDdbTokens.VALUE_CANCEL, s(OrderStatus.CANCELLED.getCode()),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 3) ?좉퇋 二쇰Ц???앹꽦?쒕떎.
    Put putNew = Put.builder()
        .tableName(orderTable)
        .item(orderItemForPrepare(cmd, now))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_PK, OrderDdbSchema.FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 4) ?댁쟾 二쇰Ц 痍⑥냼? ?좉퇋 二쇰Ц ?앹꽦???섎굹???몃옖??뀡?쇰줈 泥섎━?쒕떎.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(cancelOld).build(),
              TransactWriteItem.builder().put(putNew).build())
          .build());

    } catch (TransactionCanceledException tce) {
      // 5) ?댁쟾 二쇰Ц ?곹깭 ?먮뒗 ?좉퇋 二쇰Ц 以묐났 臾몄젣媛 ?덉쑝硫?異⑸룎濡?泥섎━?쒕떎.
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public Order cancel(CancelTxnCommand cmd, Instant now) {
    // 1) 二쇰Ц 痍⑥냼 ?붿껌 媛믪쓣 寃利앺븳??
    validator.validateCancel(cmd, now);

    // 2) 二쇰Ц 痍⑥냼 ?꾩냽 泥섎━瑜??꾪븳 Outbox ID瑜??앹꽦?쒕떎.
    String outboxId = OrderOutbox.cancelOutboxId(cmd.getId());

    // 3) 二쇰Ц??CANCELLED ?곹깭濡?蹂寃쏀븯??Update ?붿껌??援ъ꽦?쒕떎.
    Map<String, AttributeValue> cancelValues = withVersionValues(Map.of(
        OrderDdbTokens.VALUE_SUB, s(cmd.getOrderedSub()),
        OrderDdbTokens.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
        OrderDdbTokens.VALUE_CANCELLED, s(OrderStatus.CANCELLED.getCode()),
        OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(cmd.getIdempotencyKey()),
        OrderDdbTokens.VALUE_REASON, s(cmd.getReason()),
        OrderDdbTokens.VALUE_REASON_CODE,
        s(cmd.getReasonCode() == null ? OrderDdbSchema.EMPTY : cmd.getReasonCode()),
        OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())));
    String cancelCondition = OrderDdbExpressions.CONDITION_CANCEL_ALLOWED;
    if (cmd.getExpectedVer() != null) {
      cancelValues.put(OrderDdbTokens.VALUE_EXPECTED_VER, n(cmd.getExpectedVer()));
      cancelCondition += " AND " + OrderDdbExpressions.CONDITION_VERSION_MATCH;
    }

    Update updateOrder = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_CANCEL)
        .conditionExpression(cancelCondition)
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
            OrderDdbTokens.NAME_ORDERED_SUB, OrderDdbSchema.FIELD_ORDERED_SUB,
            OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
            OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
            OrderDdbTokens.NAME_CANCELLED_AT, OrderDdbSchema.FIELD_CANCELLED_AT,
            OrderDdbTokens.NAME_CANCEL_REASON, OrderDdbSchema.FIELD_CANCEL_REASON,
            OrderDdbTokens.NAME_CANCEL_REASON_CODE, OrderDdbSchema.FIELD_CANCEL_REASON_CODE)))
        .expressionAttributeValues(cancelValues)
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 4) 二쇰Ц 痍⑥냼 ?꾩냽 泥섎━瑜??꾪븳 Outbox Put ?붿껌??援ъ꽦?쒕떎.
    Put putOutbox = Put.builder()
        .tableName(orderOutboxTable)
        .item(outboxItemForCancel(cmd, outboxId, now))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_PK,
            OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 5) 二쇰Ц 痍⑥냼? Outbox ?앹꽦???섎굹???몃옖??뀡?쇰줈 泥섎━?쒕떎.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(updateOrder).build(),
              TransactWriteItem.builder().put(putOutbox).build())
          .build());

      // 6) 痍⑥냼 泥섎━??二쇰Ц Item???ㅼ떆 議고쉶?쒕떎.
      Map<String, AttributeValue> item = dynamoDb.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getId()))))
          .item();

      // 7) 議고쉶??二쇰Ц Item???꾨찓??媛앹껜濡?蹂?섑븳??
      return toOrder(item);

    } catch (TransactionCanceledException tce) {
      // 8) ?몃옖??뀡 ?ㅽ뙣 ???꾩옱 二쇰Ц ?곹깭瑜?議고쉶???ㅽ뙣 ?먯씤??遺꾨쪟?쒕떎.
      Map<String, AttributeValue> orderItem = dynamoDb.getItem(g -> g
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getId())))
              .projectionExpression(OrderDdbExpressions.PROJECTION_STATUS_SUB_IDEMPOTENCY_KEY)
              .expressionAttributeNames(Map.of(
                  OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
                  OrderDdbTokens.NAME_SUB, OrderDdbSchema.FIELD_ORDERED_SUB,
                  OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY)))
          .item();

      // 9) 二쇰Ц??議댁옱?섏? ?딆쑝硫?NOT_FOUND濡?泥섎━?쒕떎.
      if (orderItem == null || orderItem.isEmpty()) {
        throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
      }

      String storedSub = getS(orderItem.get(OrderDdbSchema.FIELD_ORDERED_SUB));
      String storedStatus = getS(orderItem.get(OrderDdbSchema.FIELD_STATUS));
      String storedIdem = getS(orderItem.get(OrderDdbSchema.FIELD_IDEMPOTENCY_KEY));

      // 10) 二쇰Ц?먭? ?ㅻⅤ硫?二쇰Ц??遺덉씪移섎줈 泥섎━?쒕떎.
      if (storedSub != null && !storedSub.equals(cmd.getOrderedSub())) {
        throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
      }

      // 11) 痍⑥냼 媛?ν븳 ?곹깭媛 ?꾨땲硫?痍⑥냼 遺덇? ?곹깭濡?泥섎━?쒕떎.
      if (!OrderStatus.PAYMENT_PENDING.getCode().equals(storedStatus)
          && !OrderStatus.CANCELLED.getCode().equals(storedStatus)) {
        throw new OrderCustomException(OrderExceptionCode.NOT_CANCELLABLE_STATUS);
      }

      // 12) 湲곗〈 硫깅벑?ㅼ? ?붿껌 硫깅벑?ㅺ? ?ㅻⅤ硫?異⑸룎濡?泥섎━?쒕떎.
      if (storedIdem != null && !storedIdem.equals(cmd.getIdempotencyKey())) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }

      // 13) ?숈씪 痍⑥냼 Outbox媛 ?대? 議댁옱?섎뒗吏 ?뺤씤?쒕떎.
      Map<String, AttributeValue> outboxItem = dynamoDb.getItem(g -> g
              .tableName(orderOutboxTable)
              .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId))))
          .item();

      if (outboxItem != null && !outboxItem.isEmpty()) {
        // 14) Outbox媛 ?대? ?덉쑝硫?硫깅벑 ?깃났?쇰줈 蹂닿퀬 ?꾩옱 二쇰Ц???ㅼ떆 議고쉶?쒕떎.
        Map<String, AttributeValue> fullOrder = dynamoDb.getItem(g -> g
                .tableName(orderTable)
                .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getId()))))
            .item();
        return toOrder(fullOrder);
      }

      // 15) 洹????몃옖??뀡 ?ㅽ뙣??異⑸룎濡?泥섎━?쒕떎.
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);

    } catch (Exception ex) {
      // 16) 遺꾨쪟?섏? ?딆? ?덉쇅???곸쐞濡?洹몃?濡??꾪뙆?쒕떎.
      throw ex;
    }
  }

  @Override
  public void putPrepareOutboxRequested(PrepareOutboxCommand c, Instant now) {
    // 1) prepare 蹂댁긽 Outbox ?붿껌 媛믪쓣 寃利앺븳??
    validator.validateOutbox(c, now);

    // 2) prepare 蹂댁긽 Outbox ????붿껌??援ъ꽦?쒕떎.
    Put put = Put.builder()
        .tableName(orderOutboxTable)
        .item(prepareOutboxItem(c, now))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 3) ?숈씪 Outbox媛 ?놁쓣 ?뚮쭔 prepare 蹂댁긽 Outbox瑜???ν븳??
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().put(put).build())
          .build());

    } catch (TransactionCanceledException tce) {
      // 4) ?숈씪 Outbox媛 ?대? ?덉쑝硫?硫깅벑 ?깃났?쇰줈 媛꾩＜?쒕떎.
    }
  }

  @Override
  public void markOutboxPublished(String outboxId, Instant now) {
    // 1) PENDING Outbox瑜?PUBLISHED ?곹깭濡?蹂寃쏀븯??Update ?붿껌??援ъ꽦?쒕떎.
    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_OUTBOX_PUBLISHED)
        .conditionExpression(OrderDdbExpressions.CONDITION_OUTBOX_PENDING)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID,
            OrderDdbTokens.NAME_ST, OrderDdbSchema.OUTBOX_FIELD_STATUS,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            OrderDdbTokens.VALUE_PENDING, s(OrderDdbSchema.OUTBOX_STATUS_PENDING),
            OrderDdbTokens.VALUE_PUBLISHED, s(OrderDdbSchema.OUTBOX_STATUS_PUBLISHED),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 2) SQS publish ?깃났 ?댄썑 Outbox ?곹깭瑜?PUBLISHED濡?蹂寃쏀븳??
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());

    } catch (TransactionCanceledException ignore) {
      // 3) ?대? ?곹깭媛 蹂寃쎈맂 Outbox??以묐났 泥섎━濡?蹂닿퀬 臾댁떆?쒕떎.
    }
  }

  @Override
  public void markOutboxProcessing(String outboxId, Instant now) {
    // 1) PENDING Outbox瑜?PROCESSING ?곹깭濡?蹂寃쏀븯??Update ?붿껌??援ъ꽦?쒕떎.
    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_OUTBOX_PROCESSING)
        .conditionExpression(OrderDdbExpressions.CONDITION_OUTBOX_PENDING)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID,
            OrderDdbTokens.NAME_ST, OrderDdbSchema.OUTBOX_FIELD_STATUS,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            OrderDdbTokens.VALUE_PENDING, s(OrderDdbSchema.OUTBOX_STATUS_PENDING),
            OrderDdbTokens.VALUE_PROCESSING, s(OrderDdbSchema.OUTBOX_STATUS_PROCESSING),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 2) Outbox ?뚮퉬 ?쒖옉 ??PROCESSING ?곹깭濡?蹂寃쏀븳??
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());

    } catch (TransactionCanceledException ignore) {
      // 3) ?대? ?ㅻⅨ ?뚮퉬?먭? 泥섎━ 以묒씠硫?以묐났 泥섎━濡?蹂닿퀬 臾댁떆?쒕떎.
    }
  }

  @Override
  public void markOutboxDone(String outboxId, Instant now) {
    // 1) Outbox瑜?DONE ?곹깭濡?蹂寃쏀븯??Update ?붿껌??援ъ꽦?쒕떎.
    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_OUTBOX_DONE)
        .conditionExpression(OrderDdbExpressions.CONDITION_OUTBOX_DONE_ALLOWED)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID,
            OrderDdbTokens.NAME_ST, OrderDdbSchema.OUTBOX_FIELD_STATUS,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            OrderDdbTokens.VALUE_PENDING, s(OrderOutboxStatus.PENDING.getCode()),
            OrderDdbTokens.VALUE_PUBLISHED, s(OrderOutboxStatus.PUBLISHED.getCode()),
            OrderDdbTokens.VALUE_PROCESSING, s(OrderOutboxStatus.PROCESSING.getCode()),
            OrderDdbTokens.VALUE_DONE, s(OrderOutboxStatus.DONE.getCode()),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 2) 泥섎━ ?꾨즺??Outbox瑜?DONE ?곹깭濡?蹂寃쏀븳??
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());

    } catch (TransactionCanceledException ignore) {
      // 3) ?대? ?꾨즺?섏뿀嫄곕굹 ?ㅻⅨ ?뚮퉬?먭? 泥섎━??寃쎌슦 以묐났 泥섎━濡?蹂닿퀬 臾댁떆?쒕떎.
    }
  }

  @Override
  public void markOutboxDone(String orderId, String refundIdemKey, String outboxId, Instant now) {
    // 1) ?섎텋 泥섎━ ?꾨즺 ??二쇰Ц??REFUNDED ?곹깭濡?蹂寃쏀븯??Update ?붿껌??援ъ꽦?쒕떎.
    Update updOrder = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(orderId)))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_REFUND_DONE)
        .conditionExpression(OrderDdbExpressions.CONDITION_REFUND_MARK_DONE_ORDER_ALLOWED)
        .expressionAttributeNames(
            withVersionName(Map.of(
                OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
                OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
                OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
                OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY)))
        .expressionAttributeValues(withVersionValues(Map.of(
            OrderDdbTokens.VALUE_REFUNDING, s(OrderStatus.REFUNDING.getCode()),
            OrderDdbTokens.VALUE_REFUNDED, s(OrderStatus.REFUNDED.getCode()),
            OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(refundIdemKey),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 2) ?섎텋 Outbox瑜?DONE ?곹깭濡?蹂寃쏀븯??Update ?붿껌??援ъ꽦?쒕떎.
    Update updOutbox = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_OUTBOX_DONE)
        .conditionExpression(OrderDdbExpressions.CONDITION_OUTBOX_DONE_FROM_PROCESSING_OR_PENDING)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID,
            OrderDdbTokens.NAME_ST, OrderDdbSchema.OUTBOX_FIELD_STATUS,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            OrderDdbTokens.VALUE_PENDING, s(OrderOutboxStatus.PENDING.getCode()),
            OrderDdbTokens.VALUE_PROCESSING, s(OrderOutboxStatus.PROCESSING.getCode()),
            OrderDdbTokens.VALUE_DONE, s(OrderOutboxStatus.DONE.getCode()),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 3) 二쇰Ц REFUNDED 蹂寃쎄낵 Outbox DONE 泥섎━瑜??섎굹???몃옖??뀡?쇰줈 ?ㅽ뻾?쒕떎.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(
              TransactWriteItem.builder().update(updOrder).build(),
              TransactWriteItem.builder().update(updOutbox).build())
          .build());
      return;

    } catch (TransactionCanceledException tce) {
      // 4) 二쇰Ц 議곌굔 ?ㅽ뙣? Outbox 議곌굔 ?ㅽ뙣 ?щ?瑜?遺꾨━???뺤씤?쒕떎.
      boolean orderCondFailed = false;
      boolean outboxCondFailed = false;

      Map<String, AttributeValue> oldOrder = null;
      Map<String, AttributeValue> oldOutbox = null;

      var reasons = tce.cancellationReasons();
      if (reasons != null && reasons.size() >= 2) {
        var r0 = reasons.get(0);
        var r1 = reasons.get(1);

        // 5) 二쇰Ц Update 議곌굔 ?ㅽ뙣 ?щ?瑜??뺤씤?쒕떎.
        if (r0 != null
            && isConditionalCheckFailed(r0.code())) {
          orderCondFailed = true;
          oldOrder = r0.item();
        }

        // 6) Outbox Update 議곌굔 ?ㅽ뙣 ?щ?瑜??뺤씤?쒕떎.
        if (r1 != null
            && isConditionalCheckFailed(r1.code())) {
          outboxCondFailed = true;
          oldOutbox = r1.item();
        }

        // 7) 議곌굔 ?ㅽ뙣媛 ?꾨땶 ?몃옖??뀡 ?ㅽ뙣???먮낯 ?덉쇅瑜??꾪뙆?쒕떎.
        if ((r0 != null && r0.code() != null
            && !isConditionalCheckFailed(r0.code()))
            || (r1 != null && r1.code() != null
            && !isConditionalCheckFailed(r1.code()))) {
          throw tce;
        }
      } else {
        throw tce;
      }

      // 8) ?댁쟾 二쇰Ц ?곹깭媛 ?놁쑝硫??꾩옱 二쇰Ц??吏곸젒 議고쉶?쒕떎.
      if (oldOrder == null) {
        oldOrder = dynamoDb.getItem(b -> b
            .tableName(orderTable)
            .key(Map.of(OrderDdbSchema.FIELD_ID, s(orderId)))
            .projectionExpression(OrderDdbExpressions.PROJECTION_STATUS_IDEMPOTENCY_KEY)
            .expressionAttributeNames(Map.of(
                OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
                OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY))
            .consistentRead(true)
        ).item();
      }

      // 9) 二쇰Ц??議댁옱?섏? ?딆쑝硫??먮낯 ?몃옖??뀡 ?덉쇅瑜??꾪뙆?쒕떎.
      if (oldOrder == null || oldOrder.isEmpty()) {
        throw tce;
      }

      String st = getS(oldOrder, OrderDdbSchema.FIELD_STATUS);
      String idem = getS(oldOrder, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY);

      // 10) 二쇰Ц???대? REFUNDED?닿퀬 媛숈? 硫깅벑?ㅼ씠硫?硫깅벑 ?깃났 ?꾨낫濡??먮떒?쒕떎.
      boolean orderAlreadyRefunded =
          OrderStatus.REFUNDED.getCode().equals(st) && refundIdemKey.equals(idem);

      // 11) ?댁쟾 Outbox ?곹깭媛 ?놁쑝硫??꾩옱 Outbox瑜?吏곸젒 議고쉶?쒕떎.
      if (oldOutbox == null) {
        oldOutbox = dynamoDb.getItem(b -> b
            .tableName(orderOutboxTable)
            .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)))
            .projectionExpression(OrderDdbExpressions.PROJECTION_STATUS)
            .expressionAttributeNames(Map.of(
                OrderDdbTokens.NAME_ST, OrderDdbSchema.OUTBOX_FIELD_STATUS))
            .consistentRead(true)
        ).item();
      }

      // 12) Outbox媛 ?대? DONE ?곹깭?몄? ?뺤씤?쒕떎.
      boolean outboxAlreadyDone = false;
      if (oldOutbox != null && !oldOutbox.isEmpty()) {
        String outboxSt = getS(oldOutbox, OrderDdbSchema.OUTBOX_FIELD_STATUS);
        outboxAlreadyDone = OrderOutboxStatus.DONE.getCode().equals(outboxSt);
      }

      // 13) 二쇰Ц ?먮뒗 Outbox媛 ?대? ?꾨즺 ?곹깭?대㈃ 硫깅벑 ?깃났?쇰줈 泥섎━?쒕떎.
      if ((orderCondFailed && orderAlreadyRefunded) || (outboxCondFailed && outboxAlreadyDone)) {
        return;
      }

      // 14) 二쇰Ц 議곌굔 ?ㅽ뙣媛 硫깅벑 ?깃났???꾨땲硫??섎텋 遺덇? ?곹깭 ?먮뒗 異⑸룎濡?泥섎━?쒕떎.
      if (orderCondFailed) {
        if (!refundIdemKey.equals(idem)) {
          throw new OrderCustomException(OrderExceptionCode.CONFLICT);
        }
        throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);
      }

      // 15) Outbox 議곌굔 ?ㅽ뙣媛 硫깅벑 ?깃났???꾨땲硫?異⑸룎濡?泥섎━?쒕떎.
      if (outboxCondFailed && !outboxAlreadyDone) {
        throw new OrderCustomException(OrderExceptionCode.CONFLICT);
      }

      // 16) 洹????ㅽ뙣??異⑸룎濡?泥섎━?쒕떎.
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void markOutboxFailed(String outboxId, String lastError, Instant now) {
    // 1) Outbox瑜?FAILED ?곹깭濡?蹂寃쏀븯??Update ?붿껌??援ъ꽦?쒕떎.
    Update upd = Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_OUTBOX_FAILED)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID,
            OrderDdbTokens.NAME_ST, OrderDdbSchema.OUTBOX_FIELD_STATUS,
            OrderDdbTokens.NAME_LAST_ERROR, OrderDdbSchema.OUTBOX_FIELD_LAST_ERROR,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            OrderDdbTokens.VALUE_FAILED, s(OrderDdbSchema.OUTBOX_STATUS_FAILED),
            OrderDdbTokens.VALUE_ERROR,
            s(lastError == null ? OrderDdbSchema.EMPTY : lastError),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 2) 泥섎━ ?ㅽ뙣??Outbox???ㅽ뙣 ?곹깭? ?ㅽ뙣 ?ъ쑀瑜?湲곕줉?쒕떎.
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().update(upd).build())
          .build());

    } catch (TransactionCanceledException ignore) {
      // 3) ?ㅽ뙣 湲곕줉 以?議곌굔 遺덉씪移섍? 諛쒖깮?대룄 ?ъ쿂由?猷⑦봽瑜?留됯린 ?꾪빐 臾댁떆?쒕떎.
    }
  }

  @Override
  public boolean tryMarkOutboxProcessing(String outboxId, Instant now) {
    try {
      // 1) PENDING/PUBLISHED/FAILED ?곹깭??Outbox瑜?PROCESSING?쇰줈 ?좎젏?쒕떎.
      dynamoDb.updateItem(r -> r
          .tableName(orderOutboxTable)
          .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)))
          .updateExpression(OrderDdbExpressions.UPDATE_SET_OUTBOX_PROCESSING)
          .conditionExpression(OrderDdbExpressions.CONDITION_OUTBOX_RETRY_PROCESSING_ALLOWED)
          .expressionAttributeNames(Map.of(
              OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID,
              OrderDdbTokens.NAME_ST, OrderDdbSchema.OUTBOX_FIELD_STATUS,
              OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT
          ))
          .expressionAttributeValues(Map.of(
              OrderDdbTokens.VALUE_PENDING, s(OrderDdbSchema.OUTBOX_STATUS_PENDING),
              OrderDdbTokens.VALUE_PUBLISHED, s(OrderDdbSchema.OUTBOX_STATUS_PUBLISHED),
              OrderDdbTokens.VALUE_FAILED, s(OrderDdbSchema.OUTBOX_STATUS_FAILED),
              OrderDdbTokens.VALUE_PROCESSING, s(OrderDdbSchema.OUTBOX_STATUS_PROCESSING),
              OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())
          ))
      );

      // 2) Outbox ?좎젏???깃났?섎㈃ true瑜?諛섑솚?쒕떎.
      return true;

    } catch (ConditionalCheckFailedException e) {
      // 3) ?대? ?ㅻⅨ ?뚮퉬?먭? ?좎젏?덇굅??泥섎━ 遺덇??ν븳 ?곹깭?대㈃ false瑜?諛섑솚?쒕떎.
      return false;
    }
  }

  @Override
  public void refundSync(RefundSyncOrderCommand cmd, Instant now) {
    // 1) ?섎텋 ?붿껌 媛믪쓣 寃利앺븳??
    validator.validateRefund(cmd, now);

    // 2) ?섎텋 硫깅벑??prefix瑜?寃利앺븳??
    validRefundPrefix(cmd.getIdempotencyKey());

    // 3) ?섎텋 ?붿껌 Outbox ID? 珥덇린 ?곹깭瑜?援ъ꽦?쒕떎.
    final String outboxId = generateOutboxId(
        OrderOutboxType.TYPE_REFUND_REQUESTED.getCode(), cmd.getOrderId());
    final String outboxPending = OrderOutboxStatus.PENDING.getCode();

    // 4) 二쇰Ц??REFUNDING ?곹깭濡?蹂寃쏀븯??Update ?붿껌??援ъ꽦?쒕떎.
    Map<String, AttributeValue> refundValues = withVersionValues(Map.of(
        OrderDdbTokens.VALUE_REFUNDING, s(OrderStatus.REFUNDING.getCode()),
        OrderDdbTokens.VALUE_SHIPPING, s(OrderStatus.SHIPPING.getCode()),
        OrderDdbTokens.VALUE_PAID, s(OrderStatus.PAID.getCode()),
        OrderDdbTokens.VALUE_CANCEL_CODE, s(cmd.getReasonCode()),
        OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()),
        OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(cmd.getIdempotencyKey())));
    String refundCondition = OrderDdbExpressions.CONDITION_REFUND_SYNC_ORDER_ALLOWED;
    if (cmd.getExpectedVer() != null) {
      refundValues.put(OrderDdbTokens.VALUE_EXPECTED_VER, n(cmd.getExpectedVer()));
      refundCondition += " AND " + OrderDdbExpressions.CONDITION_VERSION_MATCH;
    }

    Update updateOrder = Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_REFUND_SYNC)
        .conditionExpression(refundCondition)
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
            OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
            OrderDdbTokens.NAME_CANCELLED_AT, OrderDdbSchema.FIELD_CANCELLED_AT,
            OrderDdbTokens.NAME_CANCEL_CODE, OrderDdbSchema.FIELD_CANCEL_CODE,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
            OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY)))
        .expressionAttributeValues(refundValues)
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    // 5) ?섎텋 ?꾩냽 泥섎━瑜??꾪븳 Outbox Put ?붿껌??援ъ꽦?쒕떎.
    Put putOrderOutbox = Put.builder()
        .tableName(orderOutboxTable)
        .item(Map.of(
            OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId),
            OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(cmd.getOrderId()),
            OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(cmd.getIdempotencyKey()),
            OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, s(cmd.getProductId()),
            OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, s(cmd.getSub()),
            OrderDdbSchema.OUTBOX_FIELD_TYPE, s(OrderOutboxType.TYPE_REFUND_REQUESTED.getCode()),
            OrderDdbSchema.OUTBOX_FIELD_STATUS, s(outboxPending),
            OrderDdbSchema.OUTBOX_FIELD_RETRY_COUNT, n(0),
            OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()),
            OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli())
        ))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 6) 二쇰Ц REFUNDING 蹂寃쎄낵 ?섎텋 Outbox ?앹꽦???섎굹???몃옖??뀡?쇰줈 泥섎━?쒕떎.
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
      // 7) 二쇰Ц 議곌굔 ?ㅽ뙣? Outbox 以묐났 ?щ?瑜?遺꾨━???뺤씤?쒕떎.
      boolean outboxAlreadyExists = false;
      boolean orderConditionFailed = false;
      Map<String, AttributeValue> oldOrder = null;

      var reasons = tce.cancellationReasons();
      if (reasons != null && reasons.size() >= 2) {
        var r0 = reasons.get(0);
        var r1 = reasons.get(1);

        // 8) 二쇰Ц Update 議곌굔 ?ㅽ뙣 ?щ?瑜??뺤씤?쒕떎.
        if (isConditionalCheckFailed(r0.code())) {
          orderConditionFailed = true;
          oldOrder = r0.item();
        }

        // 9) Outbox Put 議곌굔 ?ㅽ뙣 ?щ?瑜??뺤씤?쒕떎.
        if (isConditionalCheckFailed(r1.code())) {
          outboxAlreadyExists = true;
        }
      }

      if (outboxAlreadyExists) {
        // 10) Outbox媛 ?대? ?덉쑝硫??꾩옱 二쇰Ц ?곹깭瑜?議고쉶??硫깅벑 ?щ?瑜??먮떒?쒕떎.
        if (oldOrder == null) {
          oldOrder = dynamoDb.getItem(b -> b
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getOrderId())))
              .consistentRead(true)
          ).item();
        }

        String status = getS(oldOrder, OrderDdbSchema.FIELD_STATUS);

        // 11) 湲곗〈 ?섎텋 ?붿껌怨?硫깅벑?ㅺ? ?ㅻⅤ硫?異⑸룎濡?泥섎━?쒕떎.
        if ((OrderStatus.REFUNDING.getCode().equals(status)
            || OrderStatus.REFUNDED.getCode().equals(status))
            && !cmd.getIdempotencyKey().equals(
            getS(oldOrder, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY))) {
          throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
        }

        // 12) ?대? ?섎텋 吏꾪뻾 ?먮뒗 ?꾨즺 ?곹깭?대㈃ 硫깅벑 ?깃났?쇰줈 泥섎━?쒕떎.
        if (OrderStatus.REFUNDING.getCode().equals(status)
            || OrderStatus.REFUNDED.getCode().equals(status)) {
          return;
        }

        throw tce;
      }

      if (orderConditionFailed) {
        // 13) 二쇰Ц 議곌굔 ?ㅽ뙣 ???꾩옱 二쇰Ц??議고쉶???곹깭瑜??뺤씤?쒕떎.
        if (oldOrder == null) {
          oldOrder = dynamoDb.getItem(b -> b
              .tableName(orderTable)
              .key(Map.of(OrderDdbSchema.FIELD_ID, s(cmd.getOrderId())))
              .consistentRead(true)
          ).item();
        }

        // 14) 二쇰Ц??議댁옱?섏? ?딆쑝硫?NOT_FOUND濡?泥섎━?쒕떎.
        if (oldOrder == null || oldOrder.isEmpty()) {
          throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
        }

        String status = getS(oldOrder, OrderDdbSchema.FIELD_STATUS);

        // 15) ?대? ?섎텋 吏꾪뻾 ?먮뒗 ?꾨즺 ?곹깭?대㈃ 硫깅벑??寃利????깃났 泥섎━?쒕떎.
        if (OrderStatus.REFUNDING.getCode().equals(status)
            || OrderStatus.REFUNDED.getCode().equals(status)) {
          assertSameRefundIdempotencyKey(oldOrder, cmd);
          return;
        }

        // 16) ?섎텋 媛?ν븳 ?곹깭媛 ?꾨땲硫??섎텋 遺덇? ?곹깭濡?泥섎━?쒕떎.
        throw new OrderCustomException(OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);
      }

      // 17) 洹????몃옖??뀡 ?ㅽ뙣???먮낯 ?덉쇅瑜??꾪뙆?쒕떎.
      throw tce;
    }
  }

  @Override
  public void putOutboxRequested(PatchTxnCommand command, Instant now) {
    // 1) 寃곗젣 ?뺤젙 Outbox ?붿껌 媛믪쓣 寃利앺븳??
    validator.validatePaymentConfirmedOutbox(command, now);

    // 2) 寃곗젣 ?뺤젙 ?꾩냽 泥섎━瑜??꾪븳 Outbox Put ?붿껌??援ъ꽦?쒕떎.
    Put put = Put.builder()
        .tableName(orderOutboxTable)
        .item(paymentConfirmedOutboxItem(command, now))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();

    try {
      // 3) ?숈씪 Outbox媛 ?놁쓣 ?뚮쭔 寃곗젣 ?뺤젙 Outbox瑜???ν븳??
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder()
          .transactItems(TransactWriteItem.builder().put(put).build())
          .build());

    } catch (TransactionCanceledException tce) {
      // 4) ?숈씪 Outbox ?앹꽦 異⑸룎?대㈃ 硫깅벑 ?깃났?쇰줈 泥섎━?쒕떎.
      if (isIdempotentPutConflict(tce)) {
        return;
      }

      // 5) 硫깅벑 異⑸룎???꾨땲硫??먮낯 ?덉쇅瑜??꾪뙆?쒕떎.
      throw tce;
    }
  }

  private static void assertSameRefundIdempotencyKey(
      Map<String, AttributeValue> oldOrder, RefundSyncOrderCommand cmd) {
    // 1) 湲곗〈 二쇰Ц???섎텋 硫깅벑?ㅻ? 議고쉶?쒕떎.
    String idempotencyKey = getS(oldOrder, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY);

    // 2) ?붿껌 硫깅벑?ㅼ? 湲곗〈 硫깅벑?ㅺ? ?ㅻⅤ硫?硫깅벑??遺덉씪移섎줈 泥섎━?쒕떎.
    if (!cmd.getIdempotencyKey().equals(idempotencyKey)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
    }
  }

  private static Map<String, String> withVersionName(Map<String, String> names) {
    Map<String, String> copy = new HashMap<>(names);
    copy.put(OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER);
    return copy;
  }

  private static Map<String, AttributeValue> withVersionValues(
      Map<String, AttributeValue> values) {
    Map<String, AttributeValue> copy = new HashMap<>(values);
    copy.put(OrderDdbTokens.VALUE_INITIAL_VER, n(0L));
    copy.put(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L));
    return copy;
  }
}
