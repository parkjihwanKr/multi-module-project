// user-infra
package com.memecommerce.user.infra.repository;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.repository.UserRepositoryV1;
import com.memecommerce.user.infra.mapper.UserDynamoMapper;
import java.time.Instant;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

public class UserRepositoryImplV1 implements UserRepositoryV1 {

  private final DynamoDbTable<User> table;

  public UserRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(
        tableName, TableSchema.fromImmutableClass(User.class));
  }

  private static void assertKeys(String sub) {
    if (sub == null)
      throw new IllegalArgumentException("sub is required");
  }

  @Override
  public Optional<User> findBySub(String sub) {
    User user = table.getItem(
        r -> r.key(k -> k.partitionValue(sub)));
    return Optional.ofNullable(user);
  }

  @Override
  public void updateLastLoginAt(String sub, Instant at){
    User user = User.builder()
        .sub(sub)
        .lastLoginAt(at)
        .build();

    long atMs = at.toEpochMilli();
    Expression cond = Expression.builder()
        .expression("(attribute_not_exists(#ts) OR :v >= #ts)") // >= 로 완화
        .putExpressionName("#ts", "lastLoginAt")
        .putExpressionValue(":v",
            software.amazon.awssdk.services.dynamodb.model.AttributeValue
                .builder().n(Long.toString(atMs)).build())
        .build();

    table.updateItem(
        UpdateItemEnhancedRequest.builder(User.class)
            .item(user)
            .ignoreNulls(true)          // 부분 업데이트
            .conditionExpression(cond)
            .build());
  }

  @Override
  public User updateOne(User user){
    assertKeys(user.getSub());

    return null;
  }

  @Override
  public void saveOne(User user) {
    assertKeys(user.getSub());
    long now = Instant.now().toEpochMilli();
    User item = UserDynamoMapper.toDomain(user, now);
    table.putItem(item);
  }

  @Override
  public boolean insertOnly(User user) {
    assertKeys(user.getSub());
    var now = Instant.now().toEpochMilli();
    var item = UserDynamoMapper.toDomain(user, now);

    var cond = Expression.builder()
        .expression("attribute_not_exists(#pk)")
        .putExpressionName("#pk", "sub")
        .build();
    try {
      table.putItem(r -> r.item(item).conditionExpression(cond));
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }
}
