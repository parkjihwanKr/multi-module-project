package com.memecommerce.domain.user.repository;

import com.memecommerce.domain.user.entity.User;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

@Repository
@RequiredArgsConstructor
public class UserRepositoryImplV1 implements UserRepositoryV1 {

  private final DynamoDbEnhancedClient enhanced;
  private final String tableName;

  private static final TableSchema<User> USER_SCHEMA =
      TableSchema.fromImmutableClass(User.class);

  private DynamoDbTable<User> table() {
    return enhanced.table(tableName, USER_SCHEMA);
  }

  // 키 누락 방지
  private static void assertKeys(User u) {
    if (u.getUserId() == null || u.getDataType() == null) {
      throw new IllegalArgumentException("userId/dataType is required");
    }
  }

  @Override
  public Optional<User> findById(String userId, String dataType) {
    Key key = Key.builder().partitionValue(userId).sortValue(dataType).build();
    return Optional.ofNullable(table().getItem(r -> r.key(key)));
  }

  @Override
  public void saveOne(User user) {
    assertKeys(user);
    table().putItem(user);
  }

  @Override
  public boolean insertOnly(User user) {
    assertKeys(user);
    Expression cond = Expression.builder()
        .expression("attribute_not_exists(#pk) AND attribute_not_exists(#sk)")
        .putExpressionName("#pk", "userId")
        .putExpressionName("#sk", "dataType")
        .build();
    try {
      table().putItem(r -> r.item(user).conditionExpression(cond));
      return true;
    } catch (ConditionalCheckFailedException alreadyExists) {
      return false;
    }
  }
}
