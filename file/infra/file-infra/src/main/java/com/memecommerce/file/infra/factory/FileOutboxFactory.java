package com.memecommerce.file.infra.factory;

import com.memecommerce.file.infra.outbox.FileOutbox;
import com.memecommerce.file.infra.outbox.FileOutboxReason;
import com.memecommerce.file.infra.outbox.FileOutboxStatus;
import com.memecommerce.file.port.usecase.result.GetFileOutboxResult;
import java.time.Instant;
import java.util.List;

public class FileOutboxFactory {
  public static FileOutbox of(GetFileOutboxResult item, Instant now){
    return FileOutbox.builder()
        .id(item.getId())
        .status(FileOutboxStatus.PENDING) // consume은 pending/failed만 오므로 의미상 PENDING로 취급
        .userSub(item.getUserSub())
        .pkList(item.getPkList())
        .skList(item.getSkList())
        .reason(FileOutboxReason.PRODUCT_CREATE_FAILED)
        .createdAt(now)
        .attempts(item.getAttempts())
        .build();
  }

  public static FileOutbox of(
      String id, String userSub, List<String> pkList,
      List<String> skList, long attempts){
    return FileOutbox.builder()
        .id(id)
        .status(FileOutboxStatus.PENDING)
        .userSub(userSub == null ? "" : userSub)
        .pkList(pkList)
        .skList(skList)
        .reason(FileOutboxReason.PRODUCT_CREATE_FAILED)
        .createdAt(Instant.now())
        .attempts(attempts)
        .build();
  }
}
