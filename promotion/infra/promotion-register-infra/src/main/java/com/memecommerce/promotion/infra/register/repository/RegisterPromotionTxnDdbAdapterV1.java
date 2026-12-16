package com.memecommerce.promotion.infra.register.repository;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.register.mapper.RegisterPromotionTxnRequestMapper;
import com.memecommerce.promotion.infra.register.validator.RegisterPromotionValidator;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class RegisterPromotionTxnDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final RegisterPromotionValidator validator;

  public RegisterPromotionTxnDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table, RegisterPromotionValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  public void create(Promotion promotion) {
    // 1) 프로모션 생성 요청 검증
    validator.validateCreate(promotion);

    try {
      // 2) Promotion row와 userSub Summary row를 하나의 트랜잭션으로 저장
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .put(
                          RegisterPromotionTxnRequestMapper.buildCreatePromotionPut(
                              table, promotion))
                      .build(),
                  TransactWriteItem.builder()
                      .update(
                          RegisterPromotionTxnRequestMapper.buildCreatePromotionSummaryUpdate(
                              table,
                              promotion.getUserSub(),
                              promotion.getStatus(),
                              promotion.getCreatedAt()))
                      .build())
              .build());
    } catch (TransactionCanceledException e) {
      throw new PromotionCustomException(PromotionExceptionCode.ALREADY_EXISTS);
    }
  }
}
