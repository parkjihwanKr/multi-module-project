package com.memecommerce.comment.adapters.lambda;

public record CatalogCommentPolicyResponse(
    String authorEligibility, String postingPeriod, String ratingCriteria,
    String ratingEffect, String hidingCriteria, String deletionCriteria,
    String appealProcedure) {

  public static CatalogCommentPolicyResponse current() {
    return new CatalogCommentPolicyResponse(
        "로그인한 회원은 구매 여부와 관계없이 상품 카탈로그에 후기를 작성할 수 있습니다.",
        "후기는 작성자가 삭제하거나 공개된 운영 기준에 따라 처리될 때까지 게시됩니다.",
        "작성자는 상품 후기에 정수 별점 1점부터 5점까지 부여합니다. 답글에는 별점을 부여하지 않습니다.",
        "별점은 해당 후기와 함께 표시됩니다. 별점에 따른 노출 순위나 혜택 차이는 없습니다.",
        "공개된 욕설·금지어 필터에 해당하는 내용만 운영자가 숨길 수 있으며 사유를 표시합니다. 낮은 별점이나 부정적 의견만으로 숨기지 않습니다.",
        "작성자는 본인의 후기를 삭제할 수 있습니다. 운영자는 임의로 후기를 삭제하지 않습니다.",
        "숨김에 대한 이의는 기존 고객센터에 후기 ID와 사유를 적어 접수할 수 있습니다. 검토 후 기준에 해당하지 않으면 복원합니다.");
  }
}
