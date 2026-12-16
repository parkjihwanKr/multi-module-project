# Commerce Catalog KB 전환 기록

AWS 계정 `436803597756`, 리전 `ap-northeast-2`, 환경 `dev`에서 적용했다.

## 새 리소스

| 항목 | 값 |
|---|---|
| 스택 / KB 이름 | `memeowhub-chatbot-commerce-catalog-dev` |
| KB ID | `Q2ZDJGVIUB` |
| 데이터 소스 이름 / ID | `commerce-catalog-documents` / `AV6KGEN6W7` |
| 원문 버킷 | `memeowhub-chatbot-commerce-catalog-ap-northeast-2-dev` |
| 원문 prefix | `commerce-catalog/` |
| 벡터 버킷 | `chatbot-commerce-catalog-ap-northeast-2-dev` |
| 벡터 인덱스 | `commerce-catalog-v1` |

기존 `products/`의 원문과 메타데이터를 복사한 후 새 KB에서 재색인했다. Ingestion `9DRCPH9K15`는 COMPLETE, 색인된 문서 2개, 실패 문서 0개다. 실제 Bedrock Retrieve 호출에서도 새 원문 경로의 결과 2개를 확인했다. 문서 복사는 최신 DB를 재조회하는 작업이 아니다.

## 검색 연결

현재 배포된 카탈로그 템플릿을 바탕으로 KB 파라미터·검색 JAR·환경 변수·연결 권한을 전환했다. 변경 집합에는 검색 Lambda 2개, 각 버전·live 별칭, 검색 IAM 정책만 포함됐고 테이블 변경은 없었다.

- 카탈로그 스택: `memeowhub-commerce-catalog-dev`, UPDATE_COMPLETE
- 상품명 검색 live 버전: `25`
- 추천 검색 live 버전: `9`
- 두 버전 모두 `COMMERCE_CATALOG_KNOWLEDGE_BASE_ID=Q2ZDJGVIUB`를 참조한다.
- 공개 상품명·추천 검색 API는 HTTP 200과 `ok=true`로 응답했다. 검증 검색어 `product`의 결과 목록은 비어 있었다. KB 검색 결과가 있어도 현재 카탈로그의 공개·판매 상태 검증에 따라 API 결과는 달라질 수 있다.

직접 Lambda Invoke 권한은 없어 공개 API로 검증했다. 별도 chatbot Lambda/스택은 이 환경에 없었고 이번 전환에서 새로 배포하지 않았다. 자동 색인 worker를 배포하려면 변경된 `deploy-chatbot.ps1`을 사용한다.

## 삭제한 레거시 리소스

- KB `memeowhub-chatbot-product-dev` (`4SUFL6XN8B`): 삭제 확인
- 기존 KB 데이터 소스 `PMGW4M7XFU`: 부재 확인
- `chatbot-product-ap-northeast-2-dev`의 `product-v1` 인덱스와 벡터: 삭제
- 벡터 버킷 `chatbot-product-ap-northeast-2-dev`: 삭제 확인

안내용 `chatbot-ap-northeast-2-dev/guide-v1`은 별도 저장소로 보존했다. 기존 원문 S3 버킷과 기존 IAM 역할은 이번 KB·벡터 삭제 범위에 포함하지 않았다.

새 배포 계약과 이전·복구 절차는 [배포 문서](../../scripts/chatbot-commerce-catalog-kb/README.md)를 참고한다.
