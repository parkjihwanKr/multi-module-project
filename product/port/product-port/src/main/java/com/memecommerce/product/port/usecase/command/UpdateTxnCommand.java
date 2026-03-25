package com.memecommerce.product.port.usecase.command;

import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;


@Builder
@Getter
public class UpdateTxnCommand {
  private final String id;
  private final String userSub;
  private final String name;
  private final String ownerNickname;
  private final String description;
  private final String status;

  private final Long quantity;
  private final BigDecimal price;

  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final boolean isCertVisibility;

  private final String previousNormalizedName;
}
