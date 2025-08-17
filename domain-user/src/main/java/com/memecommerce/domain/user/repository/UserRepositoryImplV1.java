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

  @Override
  public Optional<User> findById(String userId) {
    Key key = Key.builder()
        .partitionValue(userId)
        .sortValue(DATA_TYPE)
        .build();

    User item = table().getItem(GetItemEnhancedRequest.builder()
        .key(key)
        .consistentRead(true)
        .build());

    return Optional.ofNullable(item);
  }

  @Override
  public void saveOne(User user) {
    // PK/SK 기본값 채우기
    if (user.getUserId() == null || user.getUserId().isBlank()) {
      user.setUserId(UUID.randomUUID().toString());
    }
    if (user.getDataType() == null || user.getDataType().isBlank()) {
      user.setDataType(DATA_TYPE);
    }

    // 타임스탬프
    Instant now = Instant.now();

    // upsert
    table().putItem(user);
  }

  /** (선택) '신규만' 저장하고, 이미 있으면 false 반환하고 싶을 때 */
  public boolean insertOnly(User user) {
    if (user.getUserId() == null || user.getUserId().isBlank()) {
      user.setUserId(UUID.randomUUID().toString());
    }
    if (user.getDataType() == null || user.getDataType().isBlank()) {
      user.setDataType(DATA_TYPE);
    }
    Instant now = Instant.now();

    var cond = Expression.builder()
        .expression("attribute_not_exists(#pk) AND attribute_not_exists(#sk)")
        .putExpressionName("#pk", "userId")
        .putExpressionName("#sk", "dataType")
        .build();

    var req = PutItemEnhancedRequest.builder(User.class)
        .item(user)
        .conditionExpression(cond)
        .build();

    try {
      table().putItem(req);
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false; // 이미 존재
    }
  }
}
