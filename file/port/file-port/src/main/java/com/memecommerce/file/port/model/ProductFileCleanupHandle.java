package com.memecommerce.file.port.model;

import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ProductFileCleanupHandle {
  private final String userSub;
  private final List<String> pkList;
  private final List<String> skList;

  public boolean isEmpty() {
    return pkList == null || skList == null || pkList.isEmpty() || skList.isEmpty();
  }

  public static ProductFileCleanupHandle of(String userSub){
    return ProductFileCleanupHandle.builder()
        .userSub(userSub)
        .pkList(Collections.emptyList())
        .skList(Collections.emptyList())
        .build();
  }

  public static ProductFileCleanupHandle of(
      String userSub, List<String> pkList, List<String> skList){
    return ProductFileCleanupHandle.builder()
        .userSub(userSub)
        .pkList(pkList)
        .skList(skList)
        .build();
  }
}

