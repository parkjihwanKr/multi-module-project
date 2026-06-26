package com.memecommerce.file.domain.constant;

import java.time.Duration;

public final class FileConstant {
  private FileConstant() {}

  // canonical upload types
  public static final String PRODUCT_IMAGE = "product-image";
  public static final String PRODUCT_CERT = "product-cert";
  public static final String ROLE_DOC = "role-doc";

  // additional supported types
  public static final String POST_ASSET = "post-asset";
  public static final String PROFILE_IMAGE = "profile-image";
  public static final String EMOJI_DRAFT_IMAGE = "emoji-draft-image";
  public static final String EMOJI_PUBLIC_IMAGE = "emoji-public-image";
  public static final String MEME_EMOJI_IMAGE = "meme-emoji-image";

  // default mime type
  public static final String DEFAULT_MIME_TYPE = "application/octet-stream";
  public static final String PDF_MIME_TYPE = "application/pdf";

  public static final String DEFAULT_TYPE = ROLE_DOC;
  public static final Duration PRESIGN_TTL = Duration.ofMinutes(10);

  // legacy aliases
  public static final String ALIAS_PRODUCT_IMAGE_UNDERSCORE = "product_image";
  public static final String ALIAS_PRODUCT_IMAGES_UNDERSCORE = "product_images";
  public static final String ALIAS_PRODUCT_CERT_UNDERSCORE = "product_cert";
  public static final String ALIAS_ROLE_DOC_UNDERSCORE = "role_doc";

  // common file policy
  public static final int MAX_FILES = 20;
  public static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;

  // product file policy
  public static final long MAX_PRODUCT_IMAGE_BYTES = 5L * 1024 * 1024;
  public static final long MAX_PRODUCT_CERT_BYTES = 10L * 1024 * 1024;

  // emoji file policy
  public static final long MAX_EMOJI_IMAGE_BYTES = 5L * 1024 * 1024;

  // meme-emoji file policy
  public static final long MAX_MEME_EMOJI_IMAGE_BYTES = 10L * 1024 * 1024;

  // post file policy
  public static final long MAX_POST_IMAGE_BYTES = 10L * 1024 * 1024;

  // role proof file policy
  public static final long MAX_ROLE_PROOF_BYTES = 10L * 1024 * 1024;

  // user profile file policy
  public static final long MAX_PROFILE_IMAGE_BYTES = 5L * 1024 * 1024;

  // request field names
  public static final String SUB = "sub";
  public static final String PUB_ID = "pubId";
  public static final String S3_OBJECT_METAS = "s3ObjectMetas";
}