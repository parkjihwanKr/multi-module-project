package com.memecommerce.global.common;

import jakarta.persistence.Column;
import java.time.LocalDateTime;
import lombok.Getter;

@Getter
public class CommonEntity {

  @Column(updatable = false)
  private LocalDateTime createdAt;

  @Column
  private LocalDateTime modifiedAt;
}