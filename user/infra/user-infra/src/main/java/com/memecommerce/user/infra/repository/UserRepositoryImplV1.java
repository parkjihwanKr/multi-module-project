// user-infra
package com.memecommerce.user.infra.repository;

import com.memecommerce.user.domain.dto.PatchRoleResult;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserView;
import com.memecommerce.user.domain.repository.UserRepositoryV1;
import com.memecommerce.user.infra.mapper.UserDynamoMapper;
import java.time.Instant;
import java.util.NoSuchElementException;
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

    User current = getItem(sub);
    if (current == null) throw new IllegalArgumentException("User not found");

    User.UserBuilder merged = current.toBuilder()
        .name(userView.getName() != null ? userView.getName() : current.getName())
        .nickname(userView.getNickname() != null ? userView.getNickname() : current.getId())
        .address(userView.getAddress() != null ? userView.getAddress() : current.getAddress())
        .phoneNumber(userView.getPhoneNumber() != null ? userView.getPhoneNumber() : current.getPhoneNumber())
        .updatedAt(Instant.now());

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
  public PatchRoleResult patchRoleAndReturn(String sub, String requestRole) {
    assertKeys(sub);

    User current = getItem(sub);
    if (current == null) {
      throw new IllegalArgumentException("User not found: " + sub);
    }

    String oldRole = current.getRole().getAuthority();
    long nextVer =
        current.getVer() == null ? 0L : current.getVer() + 1L;

    String status = requestRole+"_PENDING";
    User merged = current.toBuilder()
        .status(status)
        .updatedAt(Instant.now())
        .ver(nextVer)
        .build();

    Expression cond = initExpression();
    if (current.getVer() == null) {
      cond = Expression.join(cond,
          Expression.builder()
              .expression("attribute_not_exists(#ver)")
              .putExpressionName("#ver", "ver")
              .build(),
          "AND");
    } else {
      cond = Expression.join(cond,
          Expression.builder()
              .expression("#ver = :v")
              .putExpressionName("#ver", "ver")
              .putExpressionValue(":v",
                  AttributeValue.builder().n(Long.toString(current.getVer())).build())
              .build(),
          "AND");
    }

    User updated = table.updateItem(UpdateItemEnhancedRequest.builder(User.class)
        .item(merged)
        .conditionExpression(cond)
        .returnValues(ReturnValue.ALL_NEW)
        .build());

    String newRole = updated.getRole() != null ? updated.getRole().getAuthority() : null;
    String nickname = updated.getNickname();

    return PatchRoleResult.toPatchRoleResult(oldRole, newRole, status, nickname);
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
