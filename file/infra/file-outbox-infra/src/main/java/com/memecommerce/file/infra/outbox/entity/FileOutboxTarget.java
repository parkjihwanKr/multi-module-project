package com.memecommerce.file.infra.outbox.entity;

import lombok.Builder;
import lombok.Getter;

@Getter
public final class FileOutboxTarget {

  private final String pk;
  private final String sk;

  @Builder
  private FileOutboxTarget(String pk, String sk) {
    this.pk = pk;
    this.sk = sk;
  }

  public static FileOutboxTarget of(String pk, String sk) {
    return FileOutboxTarget.builder()
        .pk(pk)
        .sk(sk)
        .build();
  }
}