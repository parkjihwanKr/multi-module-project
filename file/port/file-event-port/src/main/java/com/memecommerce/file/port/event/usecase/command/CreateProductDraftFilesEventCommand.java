package com.memecommerce.file.port.event.usecase.command;

import java.util.List;

public record CreateProductDraftFilesEventCommand(
    String userSub, String pubId, String nickname, String productId, List<Item> files) {

  public record Item(String key, String contentType, Long size, boolean certificate) {}
}
