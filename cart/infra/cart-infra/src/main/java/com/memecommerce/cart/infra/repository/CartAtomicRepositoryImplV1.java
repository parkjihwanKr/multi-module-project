package com.memecommerce.cart.infra.repository;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.infra.constant.CartDdbConstants;
import com.memecommerce.cart.infra.mapper.CartItemMapper;
import com.memecommerce.cart.infra.validator.CartValidator;
import com.memecommerce.cart.port.repository.CartAtomicRepositoryV1;
import com.memecommerce.cart.port.usecase.command.PatchCartItemQuantityCommand;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class CartAtomicRepositoryImplV1 implements CartAtomicRepositoryV1 {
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
}