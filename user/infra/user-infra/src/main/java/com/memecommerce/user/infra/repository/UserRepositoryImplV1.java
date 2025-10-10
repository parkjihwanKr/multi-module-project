// user-infra
package com.memecommerce.user.infra.repository;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserView;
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
    User user = getItem(sub);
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
  public User patchMyInfo(String sub, UserView userView) {
    assertKeys(sub); // sub null 방지
    User current = getItem(sub);

    if (current == null) {
      throw new IllegalArgumentException("User not found: " + sub);
    }

    // 2) 화이트리스트 필드만 세팅 (null 은 무시되도록)
    User toUpdate = User.builder()
        .sub(sub)
        .phoneNumber(userView.getPhone())
        .id(userView.getId())
        .address(userView.getAddress())
        .build();

    // 3) 존재 조건: PK가 반드시 있어야만 업데이트 (신규 생성 방지)
    Expression mustExist = initExpression();

    // 4) 부분 업데이트 실행 (null 은 무시)
    return table.updateItem(
        UpdateItemEnhancedRequest.builder(User.class)
            .item(toUpdate)
            .ignoreNulls(true)
            .conditionExpression(mustExist)
            .build());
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

    var cond = initExpression();

    try {
      table.putItem(r -> r.item(item).conditionExpression(cond));
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  public Expression initExpression(){
    return Expression.builder()
        .expression("attribute_exists(#pk)")
        .putExpressionName("#pk", "sub")
        .build();
  }

  public User getItem(String sub){
    return table.getItem(r -> r.key(k -> k.partitionValue(sub)));
  }
}
