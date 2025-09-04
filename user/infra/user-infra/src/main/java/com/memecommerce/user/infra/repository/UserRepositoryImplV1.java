// user-infra
package com.memecommerce.user.infra.repository;

import com.memecommerce.user.domain.constant.UserConstants;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.repository.UserRepositoryV1;
import com.memecommerce.user.infra.item.UserItem;
import com.memecommerce.user.infra.mapper.UserDynamoMapper;
import java.time.Instant;
import java.util.Optional;
import java.util.stream.StreamSupport;
import software.amazon.awssdk.core.pagination.sync.SdkIterable;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

public class UserRepositoryImplV1 implements UserRepositoryV1 {

  private final DynamoDbTable<UserItem> table;

  public UserRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(tableName, TableSchema.fromBean(UserItem.class));
  }

  private static void assertKeys(User u) {
    if (u.getSub() == null || u.getRole() == null) {
      throw new IllegalArgumentException("userId/dataType is required");
    }
  }

  @Override
  public Optional<User> findById(String userId, String dataType) {
    var key = Key.builder().partitionValue(userId).sortValue(dataType).build();
    var item = table.getItem(r -> r.key(key));
    return Optional.ofNullable(item).map(UserDynamoMapper::toDomain);
  }

  @Override
  public Optional<User> findByEmail(String email) {
    DynamoDbIndex<UserItem> emailIndex = table.index("EmailIndex");
    SdkIterable<Page<UserItem>> pages = emailIndex.query(r -> r
        .queryConditional(
            QueryConditional.keyEqualTo(k -> k.partitionValue(email)))
        .limit(1));

    return StreamSupport.stream(pages.spliterator(), false)
        .flatMap(p -> p.items().stream())
        .findFirst()
        .map(UserDynamoMapper::toDomain);
  }

  @Override
  public Optional<User> findBySubAndRole(String sub, Role role) {
    DynamoDbIndex<UserItem> userSub
        = table.index(UserConstants.PARTITION_KEY);
    SdkIterable<Page<UserItem>> pages = userSub.query(r -> r
        .queryConditional(
            QueryConditional.keyEqualTo(k -> k.partitionValue(sub)))
        .limit(1));

    return StreamSupport.stream(pages.spliterator(), false)
        .flatMap(p -> p.items().stream())
        .findFirst()
        .map(UserDynamoMapper::toDomain);
  }

  @Override
  public void updateLastLoginAt(String userId, Role role, Instant at){
    long atMs = at.toEpochMilli();

    UserItem item = UserItem.builder()
        .userId(userId)         // 필수
        .role(role)// 필수
        .lastLoginAt(atMs)      // 갱신할 필드
        .build();

    Expression cond = Expression.builder()
        .expression("attribute_exists(#pk) AND attribute_exists(#sk) AND " +
            "(attribute_not_exists(#ts) OR :v > #ts)")
        .putExpressionName("#pk", "userId")
        .putExpressionName("#sk", "dataType")
        .putExpressionName("#ts", "lastLoginAt")
        .putExpressionValue(":v", AttributeValue.builder()
            .n(Long.toString(atMs)).build())
        .build();

    table.updateItem(
        UpdateItemEnhancedRequest.builder(UserItem.class)
            .item(item)                 // 여기 필수
            .ignoreNulls(true)          // 해당 부분 때문에 '덮어쓰는 것'이 아닌 '부분 수정'
            .conditionExpression(cond)
            .build()
    );
  }

  @Override
  public void saveOne(User user) {
    assertKeys(user);
    var now = Instant.now().toEpochMilli();
    var item = UserDynamoMapper.toItem(user, now);
    table.putItem(item);
  }

  @Override
  public boolean insertOnly(User user) {
    assertKeys(user);
    var now = Instant.now().toEpochMilli();
    var item = UserDynamoMapper.toItem(user, now);

    var cond = Expression.builder()
        .expression("attribute_not_exists(#pk) AND attribute_not_exists(#sk)")
        .putExpressionName("#pk", "userId")
        .putExpressionName("#sk", "dataType")
        .build();
    try {
      table.putItem(r -> r.item(item).conditionExpression(cond));
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }
}
