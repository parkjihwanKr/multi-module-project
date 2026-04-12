package com.memecommerce.file.domain.constant;

import java.time.Duration;

public final class FileConstant {
  private FileConstant() {}

  // canonical upload types
  public static final String PRODUCT_IMAGE = "product-image";
  public static final String PRODUCT_CERT = "product-cert";
  public static final String ROLE_DOC = "role-doc";

  // additional supported types (KeyStrategy에 존재)
  public static final String POST_ASSET = "post-asset";
  public static final String PROFILE_IMAGE = "profile-image";
  public static final String EMOJI_DRAFT_IMAGE = "emoji-draft-image";
  public static final String EMOJI_PUBLIC_IMAGE = "emoji-public-image";
  public static final String MEME_EMOJI_IMAGE = "meme-emoji-image";

  // default mime type
  public static final String DEFAULT_MIME_TYPE = "application/octet-stream";
  public static final String DEFAULT_TYPE = ROLE_DOC;
  public static final Duration PRESIGN_TTL = Duration.ofMinutes(10);

  // legacy aliases (client/backward compatibility)
  public static final String ALIAS_PRODUCT_IMAGE_UNDERSCORE = "product_image";
  public static final String ALIAS_PRODUCT_IMAGES_UNDERSCORE = "product_images";
  public static final String ALIAS_PRODUCT_CERT_UNDERSCORE = "product_cert";
  public static final String ALIAS_ROLE_DOC_UNDERSCORE = "role_doc";

  public static final int MAX_FILES = 20;
  public static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;

  public static final String SUB = "sub";
  public static final String PUB_ID = "pubId";
  public static final String S3_OBJECT_METAS = "s3ObjectMetas";
}
