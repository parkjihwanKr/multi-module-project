// user-infra
package com.memecommerce.user.infra.repository;

import com.memecommerce.user.domain.converter.UserPatchSpec;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.infra.factory.UserFactory;
import com.memecommerce.user.port.repository.UserRepositoryV1;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.PutItemEnhancedRequest;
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
  public void updateLastLoginAt(User user){
    long atMs = user.getLastLoginAt().toEpochMilli();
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
  public User patchMyInfo(String sub, UserPatchSpec spec) {
    assertKeys(sub); // sub null/blank 방지

    User current = getItem(sub);
    if (current == null) throw new IllegalArgumentException("User not found");

    User.UserBuilder merged = UserFactory.merged(current, spec);

    Expression cond = initExpression(); // attribute_exists(sub)
    if (current.getVer() == null) {
      // 최초 갱신만 허용하고 경합 방지
      Expression noVersionYet = Expression.builder()
          .expression("attribute_not_exists(#ver)")
          .putExpressionName("#ver", "ver")
          .build();
      cond = Expression.join(cond, noVersionYet, "AND");
    } else {
      merged.ver(current.getVer());
    }

    return table.updateItem(
        UpdateItemEnhancedRequest.builder(User.class)
            .item(merged.build())                         // 누락 필드가 더 이상 null이 아님 → 삭제 안 됨
            .conditionExpression(cond)                    // attribute_exists(sub)
            .returnValues(ReturnValue.ALL_NEW)
            .build());
  }

  @Override
  public String getNicknameBySubOrThrow(String sub) {
    assertKeys(sub);
    User user = Optional.ofNullable(getItem(sub))
        .orElseThrow(() -> new NoSuchElementException("User not found: " + sub));
    String nick = user.getNickname();
    if (nick == null) throw new IllegalStateException("Nickname not set for sub=" + sub);
    return nick;
  }

  @Override
  public String getPubIdBySubOrThrow(String sub) {
    assertKeys(sub);
    User user = Optional.ofNullable(getItem(sub))
        .orElseThrow(() -> new NoSuchElementException("User not found: " + sub));
    String pubId = user.getPubId();
    if (pubId == null) throw new IllegalStateException("Nickname not set for sub=" + sub);
    return pubId;
  }

  @Override
  public void save(User user) {
    // 1) 필수키 검증
    assertKeys(user.getSub());

    // 2) 조건식 추가
    Expression notExists = Expression.builder()
        .expression("attribute_not_exists(#pk)")
        .expressionNames(Map.of("#pk", "sub")) // PK attribute name
        .build();

    // 3) put
    table.putItem(PutItemEnhancedRequest.builder(User.class)
        .item(user)
        .conditionExpression(notExists)
        .build());
  }

  @Override
  public User getUser(String sub){
    assertKeys(sub);
    return Optional.ofNullable(getItem(sub))
        .orElseThrow(() -> new NoSuchElementException("User not found: " + sub));
  }

  @Override
  public User patchRoleAndReturn(String sub, String requestRole) {
    assertKeys(sub);

    User current = getItemConsistentReadTrue(sub);
    if (current == null) {
      throw new IllegalArgumentException("User not found: " + sub);
    }

    if(current.getVer() == null){
      throw new IllegalArgumentException("current Ver is null");
    }

    // 요청만 하는 것이기에 권한은 안바뀜.
    String status = requestRole + "_PENDING";
    User merged = UserFactory.merged(current, status);

    User updated = table.updateItem(UpdateItemEnhancedRequest.builder(User.class)
        .item(merged)
        .returnValues(ReturnValue.ALL_NEW)
        .build());

    String nickname = updated.getNickname();
    Role requested = Role.fromAuthority(requestRole);
    Role currentRole = current.getRole();
    if (requested == currentRole) {
      throw new IllegalArgumentException("요청하신 권한은 현재 권한과 동일합니다.");
    }
    if(nickname == null){
      throw new IllegalStateException(
          "해당 유저는 닉네임이 설정을 한 뒤, 다시 시도해주시길 바랍니다.");
    }
    return updated;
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

  public User getItemConsistentReadTrue(String sub) {
    return table.getItem(r -> r.key(k -> k.partitionValue(sub))
        .consistentRead(true));
  }
}
