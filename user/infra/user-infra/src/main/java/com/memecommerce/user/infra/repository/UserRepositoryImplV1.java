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
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;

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
        .putExpressionValue(
            ":v", AttributeValue.builder().n(Long.toString(atMs)).build()).build();

    table.updateItem(
        UpdateItemEnhancedRequest.builder(User.class)
            .item(user)
            .ignoreNulls(true)          // 부분 업데이트
            .conditionExpression(cond)
            .build());
  }

  @Override
  public User patchMyInfo(String sub, UserView userView) {
    assertKeys(sub); // sub null/blank 방지

    // 1) 업데이트할 필드만 화이트리스트로 세팅 (null은 ignoreNulls(true)로 미반영)
    User toUpdate = User.builder()
        .sub(sub)
        .id(userView.getId())
        .address(userView.getAddress())
        .phoneNumber(userView.getPhoneNumber())
        .updatedAt(Instant.now())
        .build();

    Expression mustExist = initExpression();

    try {
      // 3) 부분 업데이트 실행 + ALL_NEW로 갱신 후 전체 아이템 반환
      return table.updateItem(
          UpdateItemEnhancedRequest.builder(User.class)
              .item(toUpdate)
              // .ignoreNulls(true) -> @Deprecated
              .conditionExpression(mustExist)
              .returnValues(ReturnValue.ALL_NEW)
              .build());
    } catch (ConditionalCheckFailedException e) {
      throw new IllegalArgumentException("User not found: " + sub, e);
    }
  }

  @Override
  public void saveOne(User user) {
    assertKeys(user.getSub());
    User item = UserDynamoMapper.toDomain(user);
    table.putItem(item);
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
