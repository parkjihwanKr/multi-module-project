package com.memecommerce.user.infra.service;

import com.memecommerce.user.infra.ddb.constants.UserDdbSchema;
import com.memecommerce.user.infra.repository.UserWithdrawalArchiveS3AdapterV1;
import com.memecommerce.user.infra.repository.UserWithdrawalDdbAdapterV1;
import com.memecommerce.user.port.service.UserWithdrawalArchiveServiceV1;
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

@Slf4j
@RequiredArgsConstructor
public final class UserWithdrawalArchiveServiceImplV1 implements UserWithdrawalArchiveServiceV1 {
  private static final int MAX_PAGES_PER_RUN = 4;

  private final UserWithdrawalDdbAdapterV1 withdrawalDdbAdapter;
  private final UserWithdrawalArchiveS3AdapterV1 archiveS3Adapter;

  @Override
  public void archiveReadyWithdrawals(Instant now) {
    Map<String, AttributeValue> cursor = Map.of();
    int archived = 0;
    int failed = 0;
    for (int page = 0; page < MAX_PAGES_PER_RUN; page++) {
      var readyJobs = withdrawalDdbAdapter.queryReady(cursor);
      for (var job : readyJobs.items()) {
        try {
          var sub = job.get(UserDdbSchema.FIELD_SUB).s();
          var withdrawnAt = job.get("withdrawnAt");
          // 1) 탈퇴 신청 시각이 일치하는 사용자 스냅샷 조회
          var snapshot = withdrawalDdbAdapter.getArchiveSnapshot(sub, withdrawnAt, now)
              .orElseThrow(() -> new IllegalStateException("User no longer matches the withdrawal job"));
          // 2) 아카이브 저장 후 동일한 탈퇴 작업만 완료 처리
          String archiveKey = archiveS3Adapter.putArchive(snapshot);
          if (withdrawalDdbAdapter.markArchived(sub, withdrawnAt, archiveKey, now)) {
            archived++;
          }
        } catch (RuntimeException e) {
          failed++;
          log.warn("Withdrawal archive remains pending after {}", e.getClass().getSimpleName());
        }
      }
      cursor = readyJobs.lastEvaluatedKey();
      if (cursor.isEmpty()) {
        break;
      }
    }
    log.info("Withdrawal archives stored: {}, failed: {}", archived, failed);
    if (failed > 0) {
      throw new IllegalStateException("Failed withdrawal archive jobs: " + failed);
    }
  }
}
