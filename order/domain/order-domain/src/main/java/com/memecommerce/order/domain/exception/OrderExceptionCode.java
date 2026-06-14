package com.memecommerce.order.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum OrderExceptionCode{

  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "ORDER-001",
      "?대떦 二쇰Ц??李얠쓣 ???놁뒿?덈떎."),
  NOT_MATCH_ORDER_ID(
      HttpStatusCode.BAD_REQUEST, "ORDER-002",
      "??λ맂 ?댁뿭怨??붿껌?섏떊 二쇰Ц 踰덊샇媛 ?쇱튂?섏? ?딆뒿?덈떎."),
  NOT_MATCH_ORDER_KEY(
      HttpStatusCode.BAD_REQUEST, "ORDER-003",
      "??λ맂 ?댁뿭怨??붿껌?섏떊 二쇰Ц ?ㅺ? ?쇱튂?섏? ?딆뒿?덈떎."),
  NOT_EQUAL_TO_MULTIPLY_QUANTITY_AND_PRICE(
      HttpStatusCode.BAD_REQUEST, "ORDER-004",
      "?곹뭹 ??媛쒕떦 媛寃⑷낵 ?섎웾??怨깊븳 媛믪씠 珥?媛寃⑷낵 ?쇱튂?섏? ?딆뒿?덈떎."),
  TOTAL_PRICE_IS_POSITIVE(
      HttpStatusCode.BAD_REQUEST, "ORDER-005",
      "?곹뭹??珥?媛寃⑹? ?묒닔?ъ빞?⑸땲??"),
  TOTAL_PRICE_IS_GREATER_THAN_PRICE(
      HttpStatusCode.BAD_REQUEST, "ORDER-006",
      "totalPrice???꾩닔 ?낅젰??닿퀬, price ?꾨뱶蹂대떎 ??긽 而ㅼ빞?⑸땲??"),
  ALLOWED_PRODUCT_STATUS_PAID(
      HttpStatusCode.BAD_REQUEST, "ORDER-007",
      "?곹뭹???곹깭??'PAID'留??덉슜 媛?ν빀?덈떎."),
  NOT_MATCH_ORDERED_SUB(
      HttpStatusCode.BAD_REQUEST, "ORDER-008",
      "二쇰Ц???붿껌???щ엺怨?濡쒓렇?명븳 ?щ엺怨??쇱튂?섏? ?딆뒿?덈떎."),
  ALLOWED_PRODUCT_STATUS_PREPARE(
      HttpStatusCode.BAD_REQUEST, "ORDER-009",
      "?곹뭹???곹깭??'PREPARE'留??덉슜 媛?ν빀?덈떎."),
  QUANTITY_IS_POSITIVE(
      HttpStatusCode.BAD_REQUEST, "ORDER-010",
      "?붿껌?섎뒗 ?섎웾? 1 ?댁긽?댁뼱???⑸땲??"),
  ORDER_IS_NOT_ON_SALE(
      HttpStatusCode.BAD_REQUEST, "ORDER-011",
      "?먮ℓ 以묒씠吏 ?딆? ?곹뭹??二쇰Ц?????놁뒿?덈떎."),
  ALLOWED_PRODUCT_STATUS_COMPLETED(
      HttpStatusCode.BAD_REQUEST, "ORDER-012",
      "?곹깭媛 ?꾨즺??二쇰Ц? 痍⑥냼?????놁뒿?덈떎."),
  INVALID_STATUS(
      HttpStatusCode.BAD_REQUEST, "ORDER-013",
      null),
  ALLOWED_CANCELLED(
      HttpStatusCode.BAD_REQUEST, "ORDER-014",
      "'CANCELLED' ?곹깭留??덉슜 媛?ν빀?덈떎."),
  STOCK_LOCK(
      HttpStatusCode.BAD_REQUEST, "ORDER-015",
      "?ш퀬 ???ㅻ쪟."),
  EXIST_ORDER(
      409, "ORDER-016",
      "?대떦 ?곹뭹??二쇰Ц??議댁옱?⑸땲??"),
  FAILED_PUBLISH_SQS(
      500, "ORDER-017",
      "Failed to publish order message to SQS"),
  FAILED_PARSING_JSON(
      500, "ORDER-018",
      "Failed to json parsing error to SQS"),
  UNCOMPLETED_STATUS(
      400, "ORDER-019",
      "?대떦 二쇰Ц? 誘몄셿猷??곹깭?낅땲??"),
  SAME_REQUEST_FLAG(
      400, "ORDER-020",
      "?대떦 二쇰Ц? ?대? ?먰븯???붿껌??吏꾪뻾???곹깭?낅땲??"),
  NOT_MATCH_REQUEST_ORDER_AND_PRODUCT(
      400, "ORDER-021",
      "?붿껌??二쇰Ц???곹뭹 ?뺣낫? ??λ맂 二쇰Ц???곹뭹 ?뺣낫媛 ?쇱튂?섏? ?딆뒿?덈떎."),
  CONFLICT(
      409, "ORDER-022", "Prepare Order Conflict"),
  NOT_ALLOWED_OVERWRITE(
      400, "ORDER-023", "?대떦 二쇰Ц???놁뼱????뼱?곌린瑜??????놁뒿?덈떎."),
  NEED_TO_WRITE_RECIPIENT_FIELDS(
      HttpStatusCode.BAD_REQUEST, "ORDER-024",
      "?대떦 二쇰Ц?먮뒗 ?섎졊???꾨뱶瑜??쒓린?댁빞 二쇰Ц???????덉뒿?덈떎."),
  NOT_CANCELLABLE_STATUS(
      HttpStatusCode.BAD_REQUEST, "ORDER-025",
      "?대떦 二쇰Ц? 痍⑥냼?????녿뒗 ?곹깭?낅땲??"),
  NOT_FOUND_CANCEL_REASON(
      HttpStatusCode.BAD_REQUEST, "ORDER-026",
      "?좏깮??二쇰Ц 痍⑥냼 ?ъ쑀??議댁옱?섏? ?딅뒗 ?ъ쑀?낅땲??"),
  NOT_FOUND_STATUS(
      HttpStatusCode.BAD_REQUEST, "ORDER-027",
      "議댁옱?섏? ?딅뒗 ?곹깭?낅땲??"),
  NOT_ALLOWED_TO_UPDATE_ORDER(
      HttpStatusCode.BAD_REQUEST, "ORDER-028",
      "?곹깭媛 ?꾨즺??二쇰Ц? ?섏젙??遺덇??ν빀?덈떎."),
  REFUND_RATE_IS_POSITIVE(
      HttpStatusCode.BAD_REQUEST, "ORDER-029",
      "?섎텋 ?섏튂??0~100源뚯? ?ㅼ젙 媛?ν빀?덈떎."),
  NOT_EXIST_REASON_CODE(
      HttpStatusCode.BAD_REQUEST, "ORDER-030",
      "議댁옱?섏? ?딅뒗 痍⑥냼 ?ъ쑀 肄붾뱶?낅땲??"),
  NOT_EXIST_OUTBOX_ORDER_STATUS(
      HttpStatusCode.BAD_REQUEST, "ORDER-031",
      "議댁옱?섏? ?딅뒗 ?꾩썐諛뺤뒪 ?곹깭 肄붾뱶?낅땲??"),
  NOT_EXIST_OUTBOX_ORDER_TYPE(
      HttpStatusCode.BAD_REQUEST, "ORDER-032",
      "議댁옱?섏? ?딅뒗 ?꾩썐諛뺤뒪 ???肄붾뱶?낅땲??"),
  ALREADY_DONE_OR_PROCESSING(
      HttpStatusCode.BAD_REQUEST, "ORDER-033",
      "?대? ?꾨줈?몄뒪 吏꾪뻾 以묒씠嫄곕굹 ?대? ?묒뾽???앸궃 二쇰Ц ?꾩쿂由??묒뾽?낅땲??"),
  NOT_NULL_SNAPSHOT(
      HttpStatusCode.BAD_REQUEST, "ORDER-034",
      "泥섎━瑜??????덈뒗 ?ㅻ깄?룹씠 ?놁뒿?덈떎."),
  NOT_MATCH_IDEMPOTENCY_KEY(
      HttpStatusCode.BAD_REQUEST, "ORDER-035",
      "議고쉶??二쇰Ц怨?硫깅벑???ㅺ? ?쇱튂?섏? ?딆뒿?덈떎."),
  STATUS_IS_NOT_PREPARE(
      HttpStatusCode.FORBIDDEN, "ORDER-036",
      "以鍮꾨맂 ?곹깭??二쇰Ц(?ш퀬 ?덉빟?????곹깭)留??덉슜?⑸땲??"),
  NOT_ALLOWED_TO_REFUND_STATUS(
      HttpStatusCode.FORBIDDEN, "ORDER-037",
      "?섎텋??遺덇??ν븳 二쇰Ц ?곹뭹???붿껌?섏??듬땲??"),
  WRITE_DETAILS(
      HttpStatusCode.BAD_REQUEST, "ORDER-038",
      "?ъ쑀 肄붾뱶媛 '湲고?'硫? ?ъ쑀瑜??묒꽦?댁빞?⑸땲??"),
  NOT_BLANK_REASON_CODE(
      HttpStatusCode.BAD_REQUEST, "ORDER-039",
      "?ъ쑀 肄붾뱶???꾩닔濡??묒꽦?섏뼱?쇳빀?덈떎."),
  NOT_MATCH_STATUS(
      HttpStatusCode.BAD_REQUEST, "ORDER-040",
      "?붿껌?섏떊 ?곹깭? ?쇱튂?섏? ?딆뒿?덈떎. : "),
  ALREADY_DELETE_OR_RESTORE(
      HttpStatusCode.BAD_REQUEST, "ORDER-041",
      "?대? ?붿껌??二쇰Ц? ??젣?섏뿀嫄곕굹 ?ы솢?깊솕?섏뼱?덈뒗 ?곹깭?낅땲?? "),
  INVALID_CURSOR(
      HttpStatusCode.BAD_REQUEST, "ORDER-042",
      "?섎せ???섏씠吏 而ㅼ꽌?낅땲??"),
  NOT_MATCH_ORDER_QUANTITY(
      HttpStatusCode.BAD_REQUEST, "ORDER-043",
      "?붿껌??二쇰Ц ?섎웾怨???λ맂 二쇰Ц ?섎웾???쇱튂?섏? ?딆뒿?덈떎."),
  NOT_ALLOWED_TO_UPDATE_DELETED_ORDER(
      HttpStatusCode.BAD_REQUEST, "ORDER-044",
      "??젣??二쇰Ц? ?섏젙?????놁뒿?덈떎."),
  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
