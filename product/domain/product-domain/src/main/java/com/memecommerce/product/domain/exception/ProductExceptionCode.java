package com.memecommerce.product.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum ProductExceptionCode {

  // message : null -> customExceptionMessage ?꾩슂
  NOT_FOUND(
      HttpStatusCode.NOT_FOUND,
      "PRODUCT-001",
      "?대떦 ?곹뭹??李얠쓣 ???놁뒿?덈떎."
  ),
  REQUIRED_FIELDS(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-002",
      null
  ),
  INVALID_ARGUMENT(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-003",
      null
  ),
  NOT_MATCH_ON_SALE_STATUS(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-004",
      "?꾩옱 ?곹뭹? ?먮ℓ 以묒씠吏 ?딆뒿?덈떎."
  ),
  INSUFFICIENT_STOCK(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-005",
      "?꾩옱 ?곹뭹???ш퀬?됰낫????留롮씠 ?붿껌?섏??듬땲??"
  ),
  DUPLICATE_NAME(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-006",
      "以묐났?섎뒗 ?곹뭹紐낆씠 議댁옱?⑸땲??"
  ),
  NOT_MATCH_OWNER(
      HttpStatusCode.FORBIDDEN,
      "PRODUCT-007",
      "?대떦 ?곹뭹??二쇱씤怨?濡쒓렇?명븳 ?щ엺? ?쇱튂?섏? ?딆뒿?덈떎."
  ),
  REQUIRED_TABLE(
      HttpStatusCode.INTERNAL_SERVER_ERROR,
      "PRODUCT-008",
      "?대떦 ?곹뭹???뚯씠釉??대쫫???깅줉?섏? ?딆븯?듬땲??"
  ),
  REQUIRED_DDB_CLIENT(
      HttpStatusCode.INTERNAL_SERVER_ERROR,
      "PRODUCT-009",
      "?대떦 ?곹뭹??DDB ?대씪?댁뼵?몄? ?곌껐?섏? ?딆븯?듬땲??"
  ),
  NOT_ALLOW_UPDATE_STATUS(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-010",
      "?대떦 ?곹뭹? ?섏젙?????녿뒗 ?곹깭?낅땲??"
  ),
  UNSUPPORTED_PRODUCT_TAG(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-011",
      "吏?먰븯吏 ?딅뒗 ?곹뭹 ?쒓렇?낅땲??"
  ),
  PRODUCT_IS_NOT_DELETED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-012",
      "?곹뭹????젣???곹깭媛 ?꾨떃?덈떎."
  ),
  PRODUCT_IS_DELETED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-013",
      "?대? ??젣???곹뭹?낅땲??"
  ),

  PRODUCT_DELETE_REQUEST_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-014",
      "?곹뭹 ??젣/蹂듭썝 ?붿껌 ?뺣낫媛 ?꾩슂?⑸땲??"
  ),
  PRODUCT_DELETE_CALLER_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-015",
      "?곹뭹 ??젣/蹂듭썝 ?붿껌???뺣낫媛 ?꾩슂?⑸땲??"
  ),
  PRODUCT_DELETE_TARGET_REQUIRED(
      HttpStatusCode.NOT_FOUND,
      "PRODUCT-016",
      "??젣/蹂듭썝???곹뭹 ?뺣낫瑜?李얠쓣 ???놁뒿?덈떎."
  ),
  PRODUCT_DELETE_TIME_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-017",
      "?곹뭹 ??젣/蹂듭썝 ?붿껌 ?쒓컙???꾩슂?⑸땲??"
  ),
  PRODUCT_OWNER_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-018",
      "?곹뭹 ?뚯쑀???뺣낫媛 ?꾩슂?⑸땲??"
  ),
  PRODUCT_CALLER_SUB_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-019",
      "?붿껌???앸퀎 ?뺣낫媛 ?꾩슂?⑸땲??"
  ),
  PRODUCT_ROLE_FORBIDDEN(
      HttpStatusCode.FORBIDDEN,
      "PRODUCT-020",
      "?꾩옱 ??븷濡쒕뒗 ?곹뭹 ??젣/蹂듭썝???붿껌?????놁뒿?덈떎."
  ),
  PRODUCT_DELETE_TOO_FAST(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-021",
      "?곹뭹 ?곹깭 蹂寃?吏곹썑?먮뒗 ??젣/蹂듭썝???ㅼ떆 ?붿껌?????놁뒿?덈떎."
  ),
  PRODUCT_SOFT_DELETE_NOT_ALLOWED_STATUS(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-022",
      "?꾩옱 ?곹뭹 ?곹깭?먯꽌????젣?????놁뒿?덈떎."
  ),
  PRODUCT_RESTORE_NOT_ALLOWED_STATUS(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-023",
      "?꾩옱 ?곹뭹 ?곹깭?먯꽌??蹂듭썝?????놁뒿?덈떎."
  ),
  PRODUCT_RESTORE_PREVIOUS_STATUS_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-024",
      "?곹뭹??蹂듭썝?섍린 ?꾪븳 ?댁쟾 ?곹깭 ?뺣낫媛 ?꾩슂?⑸땲??"
  ),
  PRODUCT_RESTORE_PREVIOUS_STATUS_INVALID(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-025",
      "?곹뭹??蹂듭썝?????녿뒗 ?댁쟾 ?곹깭?낅땲??"
  ),
  PRODUCT_VERSION_CONFLICT(
      409,
      "PRODUCT-026",
      "?곹뭹 ?뺣낫媛 ?대? 蹂寃쎈릺?덉뒿?덈떎. ?ㅼ떆 議고쉶 ???붿껌?댁＜?몄슂."
  ),
  PRODUCT_CONDITION_CHECK_FAILED(
      409,
      "PRODUCT-027",
      "?곹뭹 ?곹깭 蹂寃?議곌굔??留뚯”?섏? ?딆뒿?덈떎."
  ),
  PRODUCT_STATUS_CREATED_AT_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-028",
      "?곹뭹 ?곹깭 ?뺣젹???뺣낫媛 ?꾩슂?⑸땲??"
  ),
  REQUIRED_OBJECTS(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-030", null
  ),
  CREATE_PRODUCT_FORBIDDEN(
      HttpStatusCode.FORBIDDEN,
      "PRODUCT-032", "?곹뭹???앹꽦??沅뚰븳???놁뒿?덈떎."
  ),
  PATCH_PRODUCT_FORBIDDEN(
      HttpStatusCode.FORBIDDEN,
      "PRODUCT-033", "?곹뭹???섏젙??沅뚰븳???놁뒿?덈떎."
  ),
  REQUIRED_PRODUCT_SIZE(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-034", "?곹뭹 ?ъ씠利덈뒗 ?꾩닔 ?낅젰??낅땲??"
  ),
  UNSUPPORTED_PRODUCT_SIZE(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-035", "吏?먰븯吏 ?딅뒗 ?곹뭹 ?ъ씠利덉엯?덈떎."
  ),
  REQUIRED_PRODUCT_COLOR(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-036", "?곹뭹 ?됯퉼? ?꾩닔 ?낅젰??낅땲??"
  ),
  UNSUPPORTED_PRODUCT_COLOR(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-037", "?대떦 ?됯퉼? 吏?먰븯吏 ?딅뒗 ?됯퉼?낅땲??"
  ),
  REQUIRED_PRODUCT_TAG(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-038", "?곹뭹 ?쒓렇??理쒖냼 1媛??댁긽 ?꾩슂?⑸땲??"
  ),
  PRODUCT_TAG_LIMIT_EXCEEDED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-039", "?곹뭹 ?쒓렇??理쒕? 3媛쒓퉴吏留??좏깮?????덉뒿?덈떎."
  ),
  UNSUPPORTED_PRODUCT_SORT(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-040", "吏?먰븯吏 ?딅뒗 ?곹뭹 ?뺣젹 議곌굔?낅땲??"
  ),
  INVALID_PRODUCT_LIMIT(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-041", "?곹뭹 議고쉶 limit? 1 ?댁긽???レ옄?ъ빞 ?⑸땲??"
  ),
  INVALID_PRODUCT_PRICE(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-042", "?곹뭹 媛寃⑹? 0蹂대떎 而ㅼ빞 ?⑸땲??"
  ),
  INVALID_PRODUCT_PRICE_FORMAT(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-043", "?곹뭹 媛寃⑹? ?レ옄 ?뺤떇?댁뼱???⑸땲??"
  ),
  PRODUCT_STATUS_REQUIRED(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-044", "?곹뭹 ?곹깭 ?뺣낫媛 ?꾩슂?⑸땲??"
  ),
  REQUIRED_COVER_IMAGE_KEY(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-045", "????대?吏 ?ㅻ뒗 ?꾩닔 ?낅젰媛믪엯?덈떎."
  ),
  COVER_IMAGE_NOT_FOUND(
      HttpStatusCode.BAD_REQUEST,
      "PRODUCT-046", "????대?吏 ?ㅺ? ?곹뭹 ?대?吏 紐⑸줉??議댁옱?섏? ?딆뒿?덈떎."
  ),
  DDB_ERROR(
      HttpStatusCode.INTERNAL_SERVER_ERROR, "PRODUCT-047",
      "?곹뭹 ?곗씠??泥섎━ 以??ㅻ쪟媛 諛쒖깮?덉뒿?덈떎."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
