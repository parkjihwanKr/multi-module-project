package com.memecommerce.user.infra.repository;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.infra.constants.UserConstants;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;

public class UserQueryRepositoryImplV1 implements UserQueryRepositoryV1 {

  private final DynamoDbTable<User> table;

  public UserQueryRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(
        tableName, TableSchema.fromImmutableClass(User.class));
  }

  @Override
  public Optional<User> findBySub(String sub) {
    assertKeys(sub);
    return Optional.ofNullable(getItem(sub));
  }

  @Override
  public User getUser(String sub) {
    assertKeys(sub);
    return Optional.ofNullable(getItem(sub))
        .orElseThrow(() -> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }

  @Override
  public String getNicknameBySubOrThrow(String sub) {
    assertKeys(sub);

    User user = Optional.ofNullable(getItem(sub))
        .orElseThrow(() -> new UserCustomException(UserExceptionCode.NOT_FOUND));

    String nickname = user.getNickname();
    if (nickname == null || nickname.isBlank()) {
      throw new UserCustomException(UserExceptionCode.REQUIRED_FILES, UserConstants.NICKNAME);
    }
    return nickname;
  }

  @Override
  public String getPubIdBySubOrThrow(String sub) {
    assertKeys(sub);

    User user = Optional.ofNullable(getItem(sub))
        .orElseThrow(() -> new UserCustomException(UserExceptionCode.NOT_FOUND));

    String pubId = user.getPubId();
    if (pubId == null || pubId.isBlank()) {
      throw new UserCustomException(UserExceptionCode.REQUIRED_FILES, UserConstants.PUB_ID);
    }

    return pubId;
  }

  private User getItem(String sub) {
    return table.getItem(r -> r.key(k -> k.partitionValue(sub)));
  }

  private static void assertKeys(String sub) {
    ValidationAssert.requireNonBlank(UserConstants.SUB, sub);
  }
}