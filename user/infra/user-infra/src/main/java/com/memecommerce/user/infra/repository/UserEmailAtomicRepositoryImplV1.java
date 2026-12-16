package com.memecommerce.user.infra.repository;

import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.port.usecase.command.UpdateVerifiedUserEmailCommand;
import com.memecommerce.user.port.repository.UserEmailRepositoryV1;
import java.time.Clock;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

@RequiredArgsConstructor
public final class UserEmailAtomicRepositoryImplV1 implements UserEmailRepositoryV1 {
  private final DynamoDbClient client;
  private final String table;
  private final Clock clock;

  @Override
  public void updateVerifiedEmail(UpdateVerifiedUserEmailCommand command) {
    try {
      client.updateItem(UpdateItemRequest.builder().tableName(table)
        .key(Map.of("sub", AttributeValue.fromS(command.getSub())))
        .conditionExpression(command.getExpectedVer() == 0L
            ? "attribute_exists(#sub) AND (ver = :ver OR attribute_not_exists(ver))"
            : "attribute_exists(#sub) AND ver = :ver")
        .updateExpression("SET email = :email, emailVerified = :verified, updatedAt = :now ADD ver :one")
        .expressionAttributeNames(Map.of("#sub", "sub"))
        .expressionAttributeValues(Map.of(":email", AttributeValue.fromS(command.getEmail()),
            ":verified", AttributeValue.fromBool(true), ":now", AttributeValue.fromN(Long.toString(clock.millis())),
            ":ver", AttributeValue.fromN(Long.toString(command.getExpectedVer())),
            ":one", AttributeValue.fromN("1")))
        .build());
    } catch (ConditionalCheckFailedException e) {
      throw new UserCustomException(
          UserExceptionCode.CONFLICT);
    }
  }
}
