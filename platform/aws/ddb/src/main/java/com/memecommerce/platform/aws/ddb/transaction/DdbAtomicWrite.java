package com.memecommerce.platform.aws.ddb.transaction;

import com.memecommerce.common.contract.transaction.AtomicWrite;
import java.util.List;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;

public record DdbAtomicWrite(TransactWriteItem item) implements AtomicWrite {
  public DdbAtomicWrite { Objects.requireNonNull(item, "item"); }
  public static List<TransactWriteItem> items(List<AtomicWrite> writes) {
    return writes.stream().map(write -> {
      if (!(write instanceof DdbAtomicWrite ddbWrite))
        throw new IllegalArgumentException("지원하지 않는 트랜잭션 저장소입니다.");
      return ddbWrite.item();
    }).toList();
  }
}
