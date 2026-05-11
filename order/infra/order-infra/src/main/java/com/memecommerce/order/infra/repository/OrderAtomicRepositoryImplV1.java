package com.memecommerce.order.infra.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.constants.OrderDdbConstants;
import com.memecommerce.order.infra.mapper.OrderItemMapper;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.repository.OrderAtomicRepositoryV1;
import com.memecommerce.order.port.usecase.command.DeleteRestoreCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class OrderAtomicRepositoryImplV1 implements OrderAtomicRepositoryV1 {

  private final String tableName;
  private final DynamoDbClient dynamoDbClient;
  private final OrderValidator validator;

  public OrderAtomicRepositoryImplV1(
      String tableName,
      DynamoDbClient dynamoDbClient,
      OrderValidator validator) {

    // 1) Repository 실행에 필요한 테이블명과 DynamoDB Client 검증
    this.tableName = OrderRepositorySupport.requireTable(tableName);
    this.dynamoDbClient = OrderRepositorySupport.requireDynamoDbClient(dynamoDbClient);

    // 2) 주문 저장/수정 요청 검증기 존재 여부 확인
    if (validator == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    this.validator = validator;
  }

  @Override
  public void prepare(Order order) {
    // 1) 주문 생성에 필요한 도메인 규약 검증
    validator.validateCreate(order);

    try {
      // 2) 동일 주문 ID가 없을 때만 주문 생성
      dynamoDbClient.putItem(
          PutItemRequest.builder()
              .tableName(tableName)
              .item(OrderItemMapper.toItem(order))
              .conditionExpression(OrderDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_FIELD)
              .build());

    } catch (ConditionalCheckFailedException e) {
      // 3) 이미 동일 주문이 존재하면 충돌로 처리
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public Order updateOnCreate(Order order) {
    // 1) 주문 생성 갱신에 필요한 도메인 규약 검증
    validator.validateCreate(order);

    // 2) 생성 가능 상태 조건을 만족할 때 주문 Item 전체 갱신
    return updateFromItem(
        order,
        OrderDdbConstants.CONDITION_UPDATE_ON_CREATE_ALLOWED,
        Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.FIELD_ID,
            OrderDdbConstants.NAME_STATUS, OrderDdbConstants.FIELD_STATUS),
        Map.of(
            OrderDdbConstants.VALUE_PREPARE,
            AttributeValue.fromS(OrderStatus.PREPARE.getCode())));
  }

  @Override
  public Order markPaid(Order order) {
    // 1) 결제 완료 처리에 필요한 주문 도메인 검증
    validator.validateCreate(order);

    // 2) 결제 완료로 변경 가능한 상태에서만 주문 Item 전체 갱신
    return updateFromItem(
        order,
        OrderDdbConstants.CONDITION_MARK_PAID_ALLOWED,
        Map.of(
            OrderDdbConstants.NAME_ID, OrderDdbConstants.FIELD_ID,
            OrderDdbConstants.NAME_STATUS, OrderDdbConstants.FIELD_STATUS),
        Map.of(
            OrderDdbConstants.VALUE_PREPARE,
            AttributeValue.fromS(OrderStatus.PREPARE.getCode()),
            OrderDdbConstants.VALUE_CANCELLED,
            AttributeValue.fromS(OrderStatus.CANCELLED.getCode())));
  }

  @Override
  public Order markCancelled(Order order) {
    // 1) 주문 취소 처리에 필요한 도메인 규약 검증
    validator.validateCreate(order);

    // 2) 취소 가능한 주문 상태일 때만 주문 Item 전체 갱신
    return updateFromItem(
        order,
        OrderDdbConstants.CONDITION_STATUS_PREPARE_OR_CANCELLED,
        Map.of(OrderDdbConstants.NAME_STATUS, OrderDdbConstants.FIELD_STATUS),
        Map.of(
            OrderDdbConstants.VALUE_PREPARE,
            AttributeValue.fromS(OrderStatus.PREPARE.getCode()),
            OrderDdbConstants.VALUE_CANCELLED,
            AttributeValue.fromS(OrderStatus.CANCELLED.getCode())));
  }

  @Override
  public void markDeleted(Order order) {
    // 1) 삭제 처리 대상 주문의 도메인 규약 검증
    validator.validateCreate(order);

    // 2) 완료/환불/거절 상태의 주문만 삭제 처리
    updateFromItem(
        order,
        OrderDdbConstants.CONDITION_MARK_DELETED_ALLOWED,
        Map.of(OrderDdbConstants.NAME_STATUS, OrderDdbConstants.FIELD_STATUS),
        Map.of(
            OrderDdbConstants.VALUE_COMPLETED,
            AttributeValue.fromS(OrderStatus.COMPLETED.getCode()),
            OrderDdbConstants.VALUE_REFUNDED,
            AttributeValue.fromS(OrderStatus.REFUNDED.getCode()),
            OrderDdbConstants.VALUE_REJECTED,
            AttributeValue.fromS(OrderStatus.REJECTED.getCode())));
  }

  @Override
  public Order markPaidIfAwaitingPayment(String orderId) {
    // 1) 결제 완료 처리 대상 주문 ID 검증
    validator.validateId("orderId", orderId);

    // 2) 결제 완료 시각과 수정 시각 생성
    Instant now = Instant.now();

    // 3) DynamoDB 예약어 충돌 방지를 위한 필드명 매핑
    Map<String, String> names = new HashMap<>();
    names.put(OrderDdbConstants.NAME_STATUS, OrderDdbConstants.FIELD_STATUS);
    names.put(OrderDdbConstants.NAME_PAID_AT, OrderDdbConstants.FIELD_PAID_AT);
    names.put(OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.FIELD_UPDATED_AT);

    // 4) 주문 상태 전이에 필요한 값 매핑
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(OrderDdbConstants.VALUE_PAID, AttributeValue.fromS(OrderStatus.PAID.getCode()));
    values.put(OrderDdbConstants.VALUE_PREPARE, AttributeValue.fromS(OrderStatus.PREPARE.getCode()));
    values.put(
        OrderDdbConstants.VALUE_PAYMENT_PENDING,
        AttributeValue.fromS(OrderStatus.PAYMENT_PENDING.getCode()));
    values.put(
        OrderDdbConstants.VALUE_PAID_AT,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));
    values.put(
        OrderDdbConstants.VALUE_UPDATED_AT,
        AttributeValue.fromN(Long.toString(now.toEpochMilli())));

    // 5) 결제 대기 또는 준비 상태의 주문만 PAID로 변경하는 요청 생성
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(tableName)
            .key(OrderRepositorySupport.pk(orderId))
            .updateExpression(OrderDdbConstants.UPDATE_SET_MARK_PAID_IF_AWAITING_PAYMENT)
            .conditionExpression(OrderDdbConstants.CONDITION_MARK_PAID_IF_AWAITING_PAYMENT)
            .expressionAttributeNames(names)
            .expressionAttributeValues(values)
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      // 6) 주문 상태를 PAID로 원자적 변경
      UpdateItemResponse response = dynamoDbClient.updateItem(request);

      // 7) 변경된 주문 Item을 도메인 객체로 변환
      return OrderItemMapper.toDomain(response.attributes());

    } catch (Exception ex) {
      // 8) 이미 PAID 상태라면 멱등 성공으로 처리
      Order current = findCurrent(orderId);
      if (current != null && current.getStatus() == OrderStatus.PAID) {
        return current;
      }

      // 9) 그 외 조건 실패는 상태 충돌로 처리
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  @Override
  public void softDeleteOrRestore(DeleteRestoreCommand command, Instant now) {
    // 1) 삭제/복원 요청값과 요청 시각 검증
    validator.validateDeleteOrRestore(command, now);

    // 2) 요청 플래그에 따라 삭제 또는 복원 Update 요청 생성
    UpdateItemRequest request = buildDeleteRestoreRequest(command, now);

    try {
      // 3) 삭제 또는 복원 상태를 원자적으로 반영
      dynamoDbClient.updateItem(request);

    } catch (Exception ex) {
      // 4) 조건 불일치 또는 동시성 충돌은 CONFLICT로 처리
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private Order findCurrent(String id) {
    // 1) 현재 주문 Item 조회
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(tableName)
                    .key(OrderRepositorySupport.pk(id))
                    .build())
            .item();

    // 2) 주문이 없으면 null 반환
    if (item == null || item.isEmpty()) {
      return null;
    }

    // 3) 조회된 주문 Item을 도메인 객체로 변환
    return OrderItemMapper.toDomain(item);
  }

  private UpdateItemRequest buildDeleteRestoreRequest(DeleteRestoreCommand command, Instant now) {
    // 1) 삭제/복원 처리에 필요한 필드명 매핑
    Map<String, String> names = new HashMap<>();
    names.put(OrderDdbConstants.NAME_DELETED_AT, OrderDdbConstants.FIELD_DELETED_AT);
    names.put(OrderDdbConstants.NAME_IS_DELETED, OrderDdbConstants.FIELD_IS_DELETED);
    names.put(OrderDdbConstants.NAME_UPDATED_AT, OrderDdbConstants.FIELD_UPDATED_AT);
    names.put(OrderDdbConstants.NAME_VER, OrderDdbConstants.FIELD_VER);

    // 2) 삭제/복원 처리에 필요한 값 매핑
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(OrderDdbConstants.VALUE_UPDATED_AT, AttributeValue.fromS(now.toString()));
    values.put(OrderDdbConstants.VALUE_FLAG, AttributeValue.fromBool(command.isFlag()));
    values.put(OrderDdbConstants.VALUE_EXPECTED_FLAG, AttributeValue.fromBool(!command.isFlag()));
    values.put(
        OrderDdbConstants.VALUE_EXPECTED_VER,
        AttributeValue.fromN(Long.toString(command.getExpectedVer())));
    values.put(OrderDdbConstants.VALUE_VER_INCREMENT, AttributeValue.fromN("1"));

    // 3) 공통 UpdateItemRequest Builder 생성
    UpdateItemRequest.Builder builder =
        UpdateItemRequest.builder()
            .tableName(tableName)
            .key(OrderRepositorySupport.pk(command.getId()))
            .expressionAttributeNames(names)
            .expressionAttributeValues(values);

    if (command.isFlag()) {
      // 4) soft delete 요청이면 deletedAt과 isDeleted 값을 삭제 상태로 변경
      values.put(OrderDdbConstants.VALUE_DELETED_AT, AttributeValue.fromS(now.toString()));
      builder.conditionExpression(
          OrderDdbConstants.CONDITION_SOFT_DELETE_ALLOWED
              + " AND "
              + OrderDdbConstants.CONDITION_VERSION_MATCH);
      builder.updateExpression(OrderDdbConstants.UPDATE_SET_SOFT_DELETE_FIELDS);
    } else {
      // 5) restore 요청이면 deletedAt 제거와 isDeleted 복원 처리
      builder.conditionExpression(
          OrderDdbConstants.CONDITION_RESTORE_ALLOWED
              + " AND "
              + OrderDdbConstants.CONDITION_VERSION_MATCH);
      builder.updateExpression(OrderDdbConstants.UPDATE_RESTORE_FIELDS);
    }

    // 6) 삭제/복원 UpdateItemRequest 생성
    return builder.build();
  }

  private Order updateFromItem(
      Order order,
      String conditionExpression,
      Map<String, String> names,
      Map<String, AttributeValue> values) {

    // 1) 주문 도메인을 DynamoDB Item으로 변환
    Map<String, AttributeValue> item = OrderItemMapper.toItem(order);

    // 2) 호출자가 넘긴 조건식용 이름/값을 변경 가능한 Map으로 복사
    Map<String, String> updateNames = new HashMap<>(names);
    Map<String, AttributeValue> updateValues = new HashMap<>(values);

    // 3) 전체 필드 갱신을 위한 SET 표현식 생성
    StringBuilder updateExpression = new StringBuilder(OrderDdbConstants.UPDATE_SET_PREFIX);
    int index = 0;

    for (Map.Entry<String, AttributeValue> entry : item.entrySet()) {
      // 4) PK 필드는 UpdateExpression에서 제외
      if (OrderDdbConstants.FIELD_ID.equals(entry.getKey())) {
        continue;
      }

      // 5) 두 번째 필드부터 구분자 추가
      if (index > 0) {
        updateExpression.append(", ");
      }

      // 6) 필드별 name/value 토큰 생성
      String nameToken = OrderDdbConstants.NAME_FIELD_PREFIX + index;
      String valueToken = OrderDdbConstants.VALUE_VALUE_PREFIX + index;

      // 7) DynamoDB ExpressionAttributeNames/Values에 필드 매핑
      updateNames.put(nameToken, entry.getKey());
      updateValues.put(valueToken, entry.getValue());

      // 8) SET 표현식에 필드 갱신 구문 추가
      updateExpression.append(nameToken).append(" = ").append(valueToken);
      index++;
    }

    // 9) 갱신할 필드가 없으면 충돌로 처리
    if (index == 0) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }

    try {
      // 10) 조건을 만족할 때 주문 Item 전체 갱신
      UpdateItemResponse response =
          dynamoDbClient.updateItem(
              UpdateItemRequest.builder()
                  .tableName(tableName)
                  .key(OrderRepositorySupport.pk(order.getId()))
                  .updateExpression(updateExpression.toString())
                  .conditionExpression(conditionExpression)
                  .expressionAttributeNames(updateNames)
                  .expressionAttributeValues(updateValues)
                  .returnValues(ReturnValue.ALL_NEW)
                  .build());

      // 11) 갱신된 Item을 주문 도메인으로 변환
      return OrderItemMapper.toDomain(response.attributes());

    } catch (ConditionalCheckFailedException e) {
      // 12) 조건 불일치는 동시성/상태 충돌로 처리
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}