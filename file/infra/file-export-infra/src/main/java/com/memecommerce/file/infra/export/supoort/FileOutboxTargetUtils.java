package com.memecommerce.file.infra.export.supoort;

import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.infra.outbox.entity.FileOutboxTarget;
import java.util.ArrayList;
import java.util.List;

public class FileOutboxTargetUtils {
  private FileOutboxTargetUtils() {}

  public static List<FileOutboxTarget> toTargets(List<String> pkList, List<String> skList) {
    if (pkList == null || skList == null) return List.of();
    if (pkList.size() != skList.size()) {
      throw FileCustomException.invalidArgument("파일 정리 대상 pk/sk 개수가 일치하지 않습니다.");
    }

    List<FileOutboxTarget> targets = new ArrayList<>();

    for (int i = 0; i < pkList.size(); i++) {
      String pk = pkList.get(i);
      String sk = skList.get(i);

      if (pk == null || pk.isBlank()) continue;
      if (sk == null || sk.isBlank()) continue;

      targets.add(FileOutboxTarget.of(pk, sk));
    }

    return List.copyOf(targets);
  }
}
