package com.memecommerce.cart.infra.repository;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.infra.ddb.schema.CartDdbConstants;
import com.memecommerce.cart.infra.ddb.support.CartRepositorySupport;
import com.memecommerce.cart.infra.ddb.mapper.CartItemMapper;
import com.memecommerce.cart.infra.validator.CartValidator;
import com.memecommerce.cart.port.repository.CartAtomicRepositoryV1;
import com.memecommerce.cart.port.usecase.command.PatchCartItemQuantityCommand;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemResponse;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.DeleteRequest;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;
import software.amazon.awssdk.services.dynamodb.model.WriteRequest;

public class CartAtomicRepositoryImplV1 implements CartAtomicRepositoryV1 {
  private static final int BATCH_GET_THRESHOLD = 5;
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CartValidator validator;

  public CartAtomicRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, CartValidator validator) {
    this.dynamoDbClient = CartRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = CartRepositorySupport.requireTable(table);
    this.validator = Objects.requireNonNull(validator);
  }

  @Override
  public void create(Cart cart) {
    // 1) 생성 검증
    validator.validateCreate(cart);

    // 2) 도메인 객체를 DynamoDB 저장 Item으로 변환
    Map<String, AttributeValue> item = CartItemMapper.toItem(cart);

    // 3) 동일 ID가 없을 때만 저장되도록 PutItem 요청 생성
    PutItemRequest putItemRequest = PutItemRequest.builder()
        .tableName(table)
        .item(item)
        .conditionExpression(CartDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .build();

    try {
      // 4) 장바구니 항목 신규 저장
      dynamoDbClient.putItem(putItemRequest);
    } catch (ConditionalCheckFailedException ccfe) {
      // 5) 동일 ID가 이미 존재하면 충돌 예외로 변환
      throw new CartCustomException(CartExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      // 6) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new CartCustomException(CartExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public Cart patchItemQuantity(
      PatchCartItemQuantityCommand command, Instant now) {
    // 1) 수량 변경 Command와 현재 시간 검증
    validator.validatePatchItemQuantity(command, now);

    // 2) 낙관적 락 버전이 일치하는 경우에만 수량이 수정되도록 UpdateItem 요청 생성
    UpdateItemRequest request = UpdateItemRequest.builder()
        .tableName(table)
        .key(CartRepositorySupport.pk(command.getId()))
        .updateExpression(CartDdbConstants.UPDATE_PATCH_CART_ITEM_QUANTITY)
        .conditionExpression(CartDdbConstants.CONDITION_EXISTS_ID_AND_VER)
        .expressionAttributeNames(
            Map.of(
                CartDdbConstants.NAME_ID, CartDdbConstants.FIELD_ID,
                CartDdbConstants.NAME_QUANTITY, CartDdbConstants.FIELD_QUANTITY,
                CartDdbConstants.NAME_TOTAL_PRICE, CartDdbConstants.FIELD_TOTAL_PRICE,
                CartDdbConstants.NAME_UPDATED_AT, CartDdbConstants.FIELD_UPDATED_AT,
                CartDdbConstants.NAME_VER, CartDdbConstants.FIELD_VER
            )
        )
        .expressionAttributeValues(
            Map.of(
                CartDdbConstants.VALUE_QUANTITY,
                AttributeValue.fromN(String.valueOf(command.getQuantity())),
                CartDdbConstants.VALUE_TOTAL_PRICE,
                AttributeValue.fromN(String.valueOf(command.getTotalPrice())),
                CartDdbConstants.VALUE_UPDATED_AT,
                AttributeValue.fromN(String.valueOf(now.toEpochMilli())),
                CartDdbConstants.VALUE_VER,
                AttributeValue.fromN(String.valueOf(command.getExpectedVer())),
                CartDdbConstants.VALUE_VER_INC,
                AttributeValue.fromN("1")
            )
        )
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      // 3) 장바구니 항목 수량 수정 후 변경된 전체 Item 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);

      // 4) DynamoDB Item을 도메인 객체로 변환
      return CartItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException ccfe) {
      // 5) 대상 없음 또는 버전 불일치는 충돌 예외로 변환
      throw new CartCustomException(CartExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      // 6) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new CartCustomException(CartExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public void hardDeleteByIdList(List<String> idList) {
    // 1) 삭제 대상 ID 목록 검증
    validator.validateIdList(idList);

    // 2) 삭제 대상이 많으면 BatchWriteItem으로 삭제
    if (idList.size() >= BATCH_GET_THRESHOLD) {
      hardDeleteByIdListWithBatch(idList);
      return;
    }

    // 3) 삭제 대상이 적으면 DeleteItemRequest 반복 삭제
    hardDeleteByIdListWithDeleteItem(idList);
  }

  private void hardDeleteByIdListWithDeleteItem(List<String> idList) {
    for (String id : idList) {
      // 1) 삭제 대상이 존재할 때만 삭제되도록 DeleteItem 요청 생성
      DeleteItemRequest request = DeleteItemRequest.builder()
          .tableName(table)
          .key(CartRepositorySupport.pk(id))
          .conditionExpression(CartDdbConstants.CONDITION_EXISTS_ID)
          .expressionAttributeNames(
              Map.of(
                  CartDdbConstants.NAME_ID,
                  CartDdbConstants.FIELD_ID
              )
          )
          .build();

      try {
        // 2) 장바구니 항목 단건 삭제
        dynamoDbClient.deleteItem(request);
      } catch (ConditionalCheckFailedException ccfe) {
        // 3) 삭제 대상이 없으면 충돌 예외로 변환
        throw new CartCustomException(CartExceptionCode.CONFLICT);
      } catch (DynamoDbException ddbException) {
        // 4) DynamoDB 처리 실패를 도메인 예외로 변환
        throw new CartCustomException(CartExceptionCode.DDB_ERROR);
      }
    }
  }

  private void hardDeleteByIdListWithBatch(List<String> idList) {
    // 1) BatchWriteItem 삭제 요청 목록 생성
    List<WriteRequest> writeRequests = idList.stream()
        .map(this::deleteWriteRequest)
        .toList();

    // 2) BatchWriteItem 요청 생성
    BatchWriteItemRequest request = BatchWriteItemRequest.builder()
        .requestItems(Map.of(table, writeRequests))
        .build();

    try {
      // 3) 장바구니 항목 일괄 삭제
      BatchWriteItemResponse response = dynamoDbClient.batchWriteItem(request);

      // 4) 처리되지 않은 삭제 요청 재시도
      retryUnprocessedDeleteRequests(response);
    } catch (DynamoDbException ddbException) {
      // 5) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new CartCustomException(CartExceptionCode.DDB_ERROR);
    }
  }

  private WriteRequest deleteWriteRequest(String id) {
    return WriteRequest.builder()
        .deleteRequest(
            DeleteRequest.builder()
                .key(CartRepositorySupport.pk(id))
                .build())
        .build();
  }

  private void retryUnprocessedDeleteRequests(BatchWriteItemResponse response) {
    // 1) 처리되지 않은 삭제 요청 추출
    Map<String, List<WriteRequest>> unprocessedItems = response.unprocessedItems();

    // 2) DynamoDB가 처리하지 못한 요청이 없을 때까지 재시도
    while (unprocessedItems != null && !unprocessedItems.isEmpty()) {
      BatchWriteItemResponse retryResponse = dynamoDbClient.batchWriteItem(
          BatchWriteItemRequest.builder()
              .requestItems(unprocessedItems)
              .build());

      unprocessedItems = retryResponse.unprocessedItems();
    }
  }
}
