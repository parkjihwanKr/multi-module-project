package com.memecommerce.user.infra.service;

import com.memecommerce.user.infra.ddb.constants.UserDdbSchema;
import com.memecommerce.user.infra.repository.UserWithdrawalDdbAdapterV1;
import com.memecommerce.user.port.service.UserWithdrawalServiceV1;
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

@RequiredArgsConstructor
public class UserWithdrawalServiceImplV1 implements UserWithdrawalServiceV1 {
  private static final int MAX_PAGES_PER_RUN = 4;
  private final UserWithdrawalDdbAdapterV1 adapter;

  @Override
  public void prepareExpiredWithdrawals(Instant now) {
    hardDeleteCompletedWithdrawals(now);
    Map<String, AttributeValue> cursor = Map.of();
    for (int page = 0; page < MAX_PAGES_PER_RUN; page++) {
      var result = adapter.queryDue(now, cursor);
      for (var item : result.items()) {
        adapter.prepare(item.get(UserDdbSchema.FIELD_SUB).s(), item.get(UserDdbSchema.FIELD_UPDATED_AT), now);
      }
      cursor = result.lastEvaluatedKey();
      if (cursor.isEmpty()) return;
    }
  }

  private void hardDeleteCompletedWithdrawals(Instant now) {
    Map<String, AttributeValue> cursor = Map.of();
    for (int page = 0; page < MAX_PAGES_PER_RUN; page++) {
      var result = adapter.queryCompleted(cursor);
      for (var item : result.items()) {
        adapter.hardDelete(item.get(UserDdbSchema.FIELD_SUB).s(), item.get("withdrawnAt"), now);
      }
      cursor = result.lastEvaluatedKey();
      if (cursor.isEmpty()) return;
    }
  }
}
