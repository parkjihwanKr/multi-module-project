package com.memecommerce.product.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveRejectProductCommand {

  private final String sub;
  private final String id;
  private final String catalogPayloadToJson;

  @Builder
  private ApproveRejectProductCommand(String sub, String id, String catalogPayloadToJson){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.catalogPayloadToJson
        = ValidationAssert.requireNonBlank("catalogPayloadToJson", catalogPayloadToJson);
  }

  public static ApproveRejectProductCommand of(
      String sub, String id, String catalogPayloadToJson){
    return ApproveRejectProductCommand.builder()
        .sub(sub)
        .id(id)
        .catalogPayloadToJson(catalogPayloadToJson)
        .build();
  }
}
