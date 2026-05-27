package com.memecommerce.cart.infra.repository;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.infra.constant.CartDdbConstants;
import com.memecommerce.cart.infra.mapper.CartItemMapper;
import com.memecommerce.cart.infra.validator.CartValidator;
import com.memecommerce.cart.port.repository.CartAtomicRepositoryV1;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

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

    // 2) PutItemRequest 조립
    // 2) 도메인 객체를 DynamoDB 저장 Item으로 변환
    Map<String, AttributeValue> item = CartItemMapper.toItem(cart);

    // 3) 동일 ID가 없을 때만 저장되도록 PutItem 요청 생성
    PutItemRequest putItemRequest = PutItemRequest.builder()
        .tableName(table)
        .item(item)
        .conditionExpression(CartDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .build();

    try {
      // 4) 이모지 팩 신규 저장
      dynamoDbClient.putItem(putItemRequest);
    } catch (ConditionalCheckFailedException ccfe) {
      // 5) 동일 ID가 이미 존재하면 충돌 예외로 변환
      throw new CartCustomException(CartExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      // 6) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new CartCustomException(CartExceptionCode.DDB_ERROR);
    }
  }
}
