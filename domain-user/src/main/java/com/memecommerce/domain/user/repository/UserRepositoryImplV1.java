package com.memecommerce.domain.user.repository;

import com.memecommerce.domain.user.entity.User;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.GetItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.PutItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

@Repository
@RequiredArgsConstructor
public class UserRepositoryImplV1 implements UserRepositoryV1{

  private static final String TABLE = "User";
  private static final String DATA_TYPE = "USER";

  private final DynamoDbEnhancedClient enhanced;

  private DynamoDbTable<User> table() {
    return enhanced.table(TABLE, TableSchema.fromBean(User.class));
  }

  // 키 누락 방지
  private static void assertKeys(User u) {
    if (u.getUserId() == null || u.getDataType() == null) {
      throw new IllegalArgumentException("userId/dataType is required");
    }
  }

  @Override
  public Optional<User> findById(String userId, String dataType) {
    var key = Key.builder().partitionValue(userId).sortValue(dataType).build();
    return Optional.ofNullable(table().getItem(r -> r.key(key)));
  }

  @Override
  public void saveOne(User user) {
    assertKeys(user);
    table().putItem(user);
  }
  public boolean insertOnly(User user) {
    assertKeys(user);
    var cond = Expression.builder()
        .expression("attribute_not_exists(#pk) AND attribute_not_exists(#sk)")
        .putExpressionName("#pk", "userId")
        .putExpressionName("#sk", "dataType")
        .build();

    try {
      table().putItem(r -> r.item(user).conditionExpression(cond));
      return true;
    } catch (software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException e) {
      return false;
    }
  }
}
