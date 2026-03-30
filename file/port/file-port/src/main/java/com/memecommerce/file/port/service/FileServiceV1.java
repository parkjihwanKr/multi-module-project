package com.memecommerce.file.port.service;

import java.util.List;

public interface FileServiceV1 {
  void deleteProductFiles(String sub, List<String> pkList, List<String> skList);
}
