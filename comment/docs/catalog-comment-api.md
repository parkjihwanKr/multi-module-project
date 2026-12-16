# 상품 카탈로그 후기 API와 운영 기준

`commerceCatalogId`는 `CommerceCatalog.id` 값이다. 예: `PRODUCT#prd-001`.
기존 Post 댓글과 저장 테이블을 공유하지만 카탈로그 후기는 별도 `commerceCatalogId` 인덱스로 조회한다.
최상위 후기에는 1~5 정수 별점이 필수이고 답글에는 별점이 없다.
구매 이력은 작성 조건이 아니다. 모든 쓰기 요청은 세션 인증을 사용한다.

| 기능 | 경로 |
| --- | --- |
| 후기 작성 | `POST /v1/commerce-catalogs/{id}/comments` (`{"content":"...","rating":1}`) |
| 후기 목록 | `GET /v1/commerce-catalogs/{id}/comments?size=20&cursor=...` |
| 답글 작성 | `POST /v1/catalog-comments/{commentId}/replies` (`{"content":"..."}`) |
| 답글 목록 | `GET /v1/catalog-comments/{commentId}/replies?size=20&cursor=...` |
| 본인 후기·답글 수정 | `PATCH /v1/catalog-comments/{id}` (`{"content":"...","rating":5}`; 답글에는 rating 불가) |
| 본인 후기·답글 삭제 | `DELETE /v1/catalog-comments/{id}` |
| 운영자 욕설 숨김 | `PATCH /v1/catalog-comments/{id}/hide` |
| 고객센터 검토 후 운영자 복원 | `PATCH /v1/catalog-comments/{id}/restore` |
| 공개 운영 기준 | `GET /v1/catalog-comment-policy` |

## 공개 운영 기준

- 작성 자격: 로그인 회원 누구나. 구매 검증 없음.
- 게시기간: 작성자가 삭제하거나 공개된 기준에 따라 숨김 처리될 때까지 게시.
- 등급평가: 작성자가 후기마다 정수 1~5점을 입력한다. 답글에는 별점이 없다. 별점은 후기와 함께 표시되며 현재 별점에 따른 노출 순위나 혜택 차이는 없다.
- 숨김 기준: 욕설·금지어 필터에 실제로 해당하는 내용만 운영자가 `PROFANITY` 사유로 숨길 수 있다. 낮은 별점이나 부정적 의견만으로는 숨길 수 없다. 숨김 후에도 후기 ID와 사유를 반환한다.
- 삭제 기준: 작성자 본인의 삭제만 허용한다. 운영자는 후기를 임의 삭제할 수 없다. 작성자가 삭제하면 원문 대신 삭제 안내문을 남겨 답글 맥락을 보존한다.
- 이의제기: 기존 고객센터에 후기 ID와 사유를 접수한다. 운영자가 재검토하여 현재 공개된 욕설·금지어 기준에 해당하지 않으면 복원한다.

상품 후기 첫 화면에 위 기준을 노출한다. 운영 기준의 백엔드 응답과 화면 문구를 변경할 때 함께 수정한다.

근거: 현행 [전자상거래법 제21조의4](https://www.law.go.kr/LSW/lsInfoP.do?lsiSeq=282793&viewCls=lsRvsDocInfoR) 및 [시행령 제27조의3](https://www.law.go.kr/LSW/lsInfoR.do?ancYnChk=0&chrClsCd=010202&efYd=20260721&lsiSeq=288143).
