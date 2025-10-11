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
            .conditionExpression(cond)
            .build());
  }

  @Override
  public User patchMyInfo(String sub, UserView userView) {
    assertKeys(sub); // sub null/blank 방지

    // 1) 화이트리스트 + 부분 업데이트: non-null만 반영
    User.UserBuilder builder = User.builder()
        .sub(sub)
        .updatedAt(Instant.now());

    if (userView.getId() != null && !userView.getId().isBlank()) {
      builder.id(userView.getId());
    }
    if (userView.getAddress() != null) {
      builder.address(userView.getAddress());
    }
    if (userView.getPhoneNumber() != null) {
      builder.phoneNumber(userView.getPhoneNumber());
    }

    User toUpdate = builder.build();

    Expression mustExist = initExpression();
    if (userView.getVer() == null) {
      Expression noVersionYet = Expression.builder()
          .expression("attribute_not_exists(#ver)")
          .putExpressionName("#ver", "ver")
          .build();
      // static join이기에 반환 값을 mustExist에 대입해야함.
      mustExist = Expression.join(mustExist, noVersionYet, "AND");
      // ver는 세팅하지 않음(null) → @DynamoDbVersionAttribute가 1로 초기화
    } else {
      // 일반 경로: 기대 버전으로 Enhanced가 자동으로 ver 증가
      builder.ver(userView.getVer());
    }

    return table.updateItem(
        UpdateItemEnhancedRequest.builder(User.class)
            .item(toUpdate)                   // non-null만 SET
            .conditionExpression(mustExist)
            .returnValues(ReturnValue.ALL_NEW)
            .build()
    );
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
