# 상품명 검색과 키워드 추천 검색

## API와 알고리즘

| API / Handler | 책임 | 적용 방식 |
|---|---|---|
| GET /v1/commerce-catalogs/search / SearchCommerceCatalogHandler | 상품명과 비슷한 이름 검색 | 정확 일치·공개 카탈로그 이름·상품명 벡터 후보 통합 → 문자 2·3-gram 자카드 검증 → 광고 점수·관련도 정렬 → 페이지 분할 |
| GET /v1/commerce-catalogs/search/recommendations / SearchRecommendedCommerceCatalogPageHandler | 키워드의 의미와 관련된 상품 추천 | 공개 설명·카테고리·태그를 포함한 추천 문서의 코사인 기반 의미 검색 |

상품명 검색은 검색어 q를 필수로 받는다. 추천 API는 기존 q 또는 상품명(name)·설명(description)·유형(type)·카테고리(category)·태그(tags)를 받으며, 이름·설명을 의미 검색 문장으로 변환하고 나머지는 명시적 필터로 사용한다. 이름·설명 없이 필터만 입력하면 선택한 조건으로 검색 문장을 구성한다. 모든 입력이 비어 있으면 거부한다. 추천 API는 아래의 제한된 분위기·유형 추출 정책도 적용한다. 자연어에서 색상·사이즈를 자동 추출하거나 등록되지 않은 소재·계절·용도를 생성하지 않는다. 상품 코드 검색과 사용자 행동에 따른 개인화 추천도 포함하지 않는다.

코사인 거리는 현재 상품 S3 Vectors 인덱스의 DistanceMetric: cosine 설정으로 계산한다. Lambda가 전체 벡터를 내려받아 다시 계산하지 않는다. n-gram과 자카드는 CatalogTitleSimilarityPolicy에서 실행하며 추천 검색에는 적용하지 않는다.

## 상품명 검색

1. NFKC, 영문 소문자화, 기호 및 공백 정리로 비교용 문자열을 만든다. 표시용 원본 상품명은 변경하지 않는다.
2. 공백을 제거한 정규화 상품명을 SHA-256으로 변환한 searchNameKey를 SearchNameIndex에 Query한다. 이름 인덱스는 searchNameKey HASH / id RANGE이며 KEYS_ONLY다. 정확 일치는 벡터 후보에 포함되지 않아도 조회할 수 있다.
3. `SourceStatusUpdatedAtIndex`의 공개 판매 상태 파티션에서 ID와 이름을 조회해 부분 일치 후보를 추가한다. 예를 들어 `이모지`는 `이모지-01`, `이모지-02`를 포함한다. 이름 인덱스와 TITLE 벡터 조회 결과를 합쳐 catalogId 기준으로 중복을 제거한다. 벡터 조회는 요청당 50개씩 진행한다.
4. 현재 공개 여부·판매 상태·옵션·가격을 재검증하고, 상품명의 문자 2·3-gram 집합 자카드 정책을 통과한 후보만 남긴다. 코드 포인트 기준으로 문자를 분리한다.
5. 최신 CommerceCatalog.searchBoostScore 내림차순으로 정렬한다. 동점은 정확 일치 → 모든 검색 단어 포함 → 나머지 유사 일치, 자카드 점수 내림차순, catalogId 순이다. 정렬 완료 후 limit 단위로 나눈다.

자카드는 교집합 크기 / 합집합 크기다. CatalogTitleMinimumJaccard 기본값 0.25는 조정 가능한 시작값이며 평가로 검증한 품질 보장은 아니다. 한 글자 검색어는 실제 문자열 포함 여부로 판단한다.

광고 점수가 높아도 검색 조건이나 상품명 유사도 검증을 통과하지 못하면 제외한다. 숫자 단위 비교에서는 앞자리 0을 제거한다. `KB-1`은 `KB-01`과 일치하고 `KB-10`과는 구분한다. 이름 후보 조회 비용은 선택된 공개 상태 파티션의 상품 수에 비례한다.

## 키워드 추천 검색

추천 API의 `CatalogRecommendationQueryPolicy`는 `큐트한`, `큐트`, `cute`를 `귀여운`으로 정규화한다. 별도 `tags` 조건이 없으면 문장에 독립된 표현으로 등장한 기존 분위기 태그의 한글 표시값을 태그 코드로 변환한다. 예를 들어 `큐트한 이모지 하나 추천해줘`는 의미 검색어 `귀여운 이모지 하나 추천해줘`, `tags=[CUTE]`, `type=EMOJI`가 된다. `로맨틱한 이모지 하나 추천해주세요`는 `tags=[ROMANTIC]`, `type=EMOJI`가 된다.

유형을 별도로 지정하지 않은 경우 `이모지`/`emoji`는 EMOJI, `밈모지`/`밈 이모지`/`meme emoji`는 MEME_EMOJI로 보완한다. 명시한 `type`과 `tags`는 각각 추출 조건보다 우선한다. 부정 표현이 있으면 단순 키워드 추출을 생략하고 문맥을 의미 검색에 전달한다. 이는 일반적인 형태소 분석기가 아니므로 모든 조사·활용·부정 문장을 해석하지는 않는다. 상품명·카테고리·색상·사이즈·요청 수량은 자연어에서 자동 추출하지 않으며 기존 파라미터와 의미 검색을 유지한다. 문장의 `하나`도 명시한 `limit=5`를 변경하지 않는다.

추출한 태그와 유형은 KB 메타데이터 필터와 최신 카탈로그 검증 양쪽에 적용한다. 등록된 태그가 일치하지 않으면 추천하지 않는다. 일반 상품명 검색 API에는 이 정책을 적용하지 않으며, 커서는 사용자가 전달한 원래 검색어와 조건을 기준으로 유지한다.

RECOMMENDATION 문서의 구성은 상품명, 공개 설명, 카테고리, 등록 태그다. 태그는 기존 코드의 한글 표시값으로 표현한다. HTML 태그·script/style 본문·연속 공백을 정리하고 문서 필드의 길이를 제한한다.

예:
상품명: 고양이 머그컵
설명: 검수된 판매자 상품 설명
카테고리: KITCHEN
태그: 귀여운, 선물

선물 태그가 없거나 설명에 용도가 없으면 집들이 등의 용도를 추가하지 않는다. 명시적 옵션 조건은 메타데이터 필터와 현재 카탈로그 대조로 확인한다.

추천은 모든 공급자 페이지의 후보를 합치고 현재 공개 조건을 재검증한 뒤 searchBoostScore 내림차순으로 정렬한다. 동점은 Bedrock의 의미 관련도 순서를 유지하며 이름 문자열의 일치 여부로 제외하지 않는다. CatalogRecommendationMinimumScore는 별도로 조정한다. Bedrock score를 광고 점수·자카드 값과 합산하거나 코사인 확률로 해석하지 않는다.

## 문서와 색인

기존 상품 KB와 S3 Vectors를 재사용하고 documentType 메타데이터로 문서를 구분한다.

- commerce-catalog/<catalogId SHA-256>.txt: TITLE, 상품명만 포함
- commerce-catalog/<catalogId SHA-256>.recommendation.txt: RECOMMENDATION, 설명·카테고리·태그 포함
- 각 문서의 .metadata.json: catalogId/sourceType/category/status/tags/colors/sizes/documentType

두 API는 자기 documentType만 조회한다. 고객센터는 기존 안내 KB만 사용한다. 상품 KB의 chunking NONE 설정을 유지해 상품당 문서 두 개를 생성한다. 기존 한 문서보다 임베딩 대상·벡터 수·S3 쓰기가 늘어나므로 두 경로의 품질을 함께 평가한다.

상품 변경 이벤트는 기존 Outbox → projection → Stream → SQS FIFO → 색인 worker를 따른다. 공개 대상이 아니면 두 문서와 메타데이터를 모두 삭제한다. 부분 실패 시 기존 큐 재시도로 두 문서의 구성을 반복한다.

검색용 이름 키는 projection 생성·수정 시 저장한다. 기존 데이터는 별도로 보정해야 한다. GSI와 KB 모두 비동기적으로 반영되므로 갱신 직후 누락은 가능하다. 현재 DDB 검증은 오래된 비공개 후보를 제외하지만 아직 색인되지 않은 상품을 복구하지 않는다.

## 공통 요청과 응답

| QueryString | 계약 |
|---|---|
| q | 상품명 검색 필수, 추천은 기존 자연어 검색용. 1~1000자 |
| name / description | 추천 전용 선택 입력. 각각 최대 100/700자. 백엔드에서 의미 검색 문장으로 변환 |
| type | PRODUCT / EMOJI / MEME_EMOJI / EMOJI_ITEM |
| category | CommerceCatalogCategory 코드 |
| status | ON_SALE / COMING_SOON, 미지정 시 두 상태 |
| tags | 쉼표 구분, 최대 10개, 모두 충족 |
| colors / sizes | 각각 쉼표 구분, 최대 10개, 하나 이상 충족 |
| minPrice / maxPrice | 현재 가격 기준 사후 필터 |
| sort | 호환성을 위해 RELEVANCE만 허용. 실제 정렬은 광고 점수 우선, 동점 관련도 |
| limit | 최종 응답 페이지 크기 1~50, 기본 20 |
| nextToken | 이전 data.nextCursor를 변경 없이 전달 |

응답은 StandardResponse<PageResult<SearchCatalogsResponse>>다. data는 items/nextCursor/hasMore를 포함한다. item의 id는 상세 화면용 sourceId이며 sourceType/title/description/category/color/size/tags/price/coverImageKey/status/searchBoostScore를 반환한다.

두 검색 API의 토큰은 호환되지 않는다. 검색어·필터·페이지 크기가 바뀌면 토큰을 초기화한다. 커서 버전 2는 검색 종류·조건·정렬 후 offset을 검증하며 인증 정보를 담지 않는다. 기존 버전 1 및 Bedrock 원본 토큰은 재사용할 수 없으므로 배포 후 첫 페이지부터 다시 검색한다.

현재 조건을 통과한 정렬 결과가 실제로 더 있을 때만 hasMore=true다. 각 요청은 후보를 다시 조회하므로 상품 상태·광고 점수·색인이 변경되면 페이지 경계가 달라질 수 있다. 조건이 변하지 않은 후보 집합에서는 페이지 사이에도 광고 점수 내림차순을 유지한다. 후보 조회와 DDB 검증을 모두 수행하므로 요청 시간과 호출 비용은 후보 수에 비례하며, 기존 25초 처리 예산을 넘으면 부분 정렬 결과를 반환하지 않고 실패한다. 후보가 많아지면 서버 측 검색 결과 스냅샷/캐시를 별도로 도입해야 한다.

프론트 검색 및 추천은 점수가 0이 아닌 상품에 `광고 · AD` 배지와 구분 테두리를 표시한다. 상단에 광고 우선 정렬과 동점 관련도 기준도 고지하며, 인기순·품질순으로 표시하지 않는다. 프로모션 광고 점수의 생성·만료 처리는 별도 프로모션 작업 범위다.

## 기존 데이터 준비와 배포

운영에서는 문서 준비와 이름 키 보정을 완료한 다음 새 검색 API 버전을 활성화한다.

1. 최신 projection consumer와 상품 색인 worker JAR를 준비한다. 두 문서의 S3 경로는 기존 CommerceCatalogDataSource의 commerce-catalog/ prefix에 포함되므로 KB를 새로 생성하지 않는다.
2. 기존 카탈로그 이름 키를 미리 확인한다.

   python commerce-catalog/scripts/backfill-search-names.py --catalog-table <catalog-table>

3. 결과를 확인한 뒤 같은 명령에 --apply를 추가해 반영한다. 실행자에게 기존 SourceTypeUpdatedAtIndex의 dynamodb:Query와 테이블의 dynamodb:UpdateItem이 필요하다. 현재 이름을 조건으로 비교하므로 동시 수정 상품을 덮어쓰거나 삭제 상품을 다시 생성하지 않는다. 건너뛴 수정 건은 재실행한다.
4. 최신 색인 worker로 bootstrap을 실행한다.

   python chatbot/scripts/bootstrap-index.py --stack <chatbot-stack> --catalog-table <catalog-table> --region ap-northeast-2

5. IndexQueue 처리와 DLQ를 확인하고 KB ingestion COMPLETE를 기다린다. 기존 문서에는 documentType이 없으므로 이 재색인이 필수다.
6. SearchNameIndex를 포함한 catalog 템플릿과 최신 search/consumer JAR를 배포하고 GSI ACTIVE를 확인한다. CommerceCatalogKnowledgeBaseId를 설정하면 두 검색 Lambda와 route가 활성화된다.
7. 이름 정확 조회, 유사 이름, 키워드 추천, 필터·커서와 고객센터를 실제 AWS에서 확인한다.

신규 환경은 독립 상품 KB 스택 `chatbot-commerce-catalog-{환경}` → catalog 검색/테이블/stream → chatbot 안내/worker 순서로 배포한다. 상품 KB 생성은 Claude 승인과 독립적이다. CommerceCatalogKnowledgeBaseId가 빈 값이면 템플릿의 검색 route와 Lambda는 비활성화되므로 기본 배포 스크립트는 상품 KB를 먼저 준비하고 ID를 필수 전달한다.

기본 설정:
- CatalogSearchMinimumScore=0: 이름 후보의 Bedrock score 하한
- CatalogTitleMinimumJaccard=0.25: 유사 이름의 자카드 하한
- CatalogRecommendationMinimumScore=0: 추천 후보의 Bedrock score 하한

0인 Bedrock score 하한은 낮은 관련도를 자동으로 배제하는 품질 기준이 아니다. 대표 한국어 질의와 정답 후보 목록을 준비해 이름 검색 Precision@K, 추천 Recall@K/NDCG, 지연 시간과 빈 결과 비율을 평가한 뒤 각각 조정한다.

로컬 코드/템플릿 수정은 실제 AWS 리소스 배포나 CommerceCatalogDataSource DELETE_FAILED 복구를 수행하지 않는다. 기존 검색 저장소의 관리 권한 제거는 해당 리소스 삭제가 끝난 뒤 적용한다.

## 수동 배포 스크립트

scripts/deploy-commerce-catalog.ps1은 KB ID와 소유 스택을 명시하지 않은 기본 실행에서 같은 환경의 `memeowhub-chatbot-commerce-catalog-{환경}` KB를 먼저 조회해 재사용한다. 기존 KB가 없을 때만 deploy-chatbot-commerce-catalog-kb.ps1을 호출해 생성·복구한다. 따라서 상품 KB 스택을 삭제하고 Retain 리소스만 남긴 환경에서도 기존 KB를 참조할 수 있으며, 리소스 소유권을 새 스택으로 가져오거나 KB를 삭제하지 않는다. 같은 이름이 여러 개이거나 권한 오류·비정상 상태이면 중단한다.

-CommerceCatalogKbStackName은 명시한 상품 KB 스택의 준비·관리를 요청하는 옵션이다. 스택이 없고 Retain KB만 남아 있으면 이 옵션 대신 -CommerceCatalogKnowledgeBaseId를 사용한다. -ChatbotStackName은 기존 호출 호환용 출력 조회 옵션이다. 연결 전에 실제 KB가 ACTIVE인 S3 Vectors KB인지 검사한다. 배포 후 두 검색 route의 존재도 검사한다. -DisableSearch는 명시적으로 검색 없이 배포할 때만 사용한다.

-CheckOnly는 기존 KB 연결과 인증 스택 출력을 읽기 전용으로 검사하고 종료한다. 빌드·S3 업로드·KB 생성·동기화·스택 배포를 실행하지 않으며, KB가 없으면 준비 필요 오류로 종료한다. -ValidateOnly와 동시에 사용할 수 없다. 기존 KB를 재사용하는 카탈로그 배포는 원문 업로드·ingestion을 실행하지 않으므로 문서 변경 시 색인 작업을 별도로 완료해야 한다.

- 검증만: .\scripts\deploy-commerce-catalog.ps1 -ValidateOnly
- 기존 상품 KB 연결 확인만: .\scripts\deploy-commerce-catalog.ps1 -CheckOnly
- Burst 템플릿 검증: .\scripts\deploy-commerce-catalog.ps1 -TemplateFile burst-commerce.catalog.yml -ValidateOnly
- 상품 KB와 카탈로그 검색 배포: .\scripts\deploy-commerce-catalog.ps1
- 기존 검색 비활성화: .\scripts\deploy-commerce-catalog.ps1 -DisableSearch
- 상품 KB 준비 후: .\scripts\deploy-commerce-catalog.ps1 -CommerceCatalogKnowledgeBaseId <상품-KB-ID>
- 상품 KB 스택 지정: .\scripts\deploy-commerce-catalog.ps1 -CommerceCatalogKbStackName chatbot-commerce-catalog-dev
- -CatalogSearchMinimumScore, -CatalogTitleMinimumJaccard, -CatalogRecommendationMinimumScore로 임계값을 전달한다.
- -DeployEnv, -Region, -Profile, -StackName, -CatalogTableName, -ArtifactBucket을 환경에 맞게 지정할 수 있다.

상품명 검색과 추천 검색은 같은 SearchArtifactKey JAR를 사용한다. SearchTimeout은 28초로 전달하고 기존 검색 엔진용 파라미터는 전달하지 않는다. 기본적으로 관련 테스트 후 빌드하며 -SkipTests를 명시할 때만 생략한다. 이름 키 보정과 문서 재색인을 자동 실행하지는 않는다.

scripts/deploy-chatbot.ps1은 고객센터와 상품 문서 색인 worker를 배포하고, 성공 시 상품 KB ID를 사용한 카탈로그 배포 명령과 TITLE/RECOMMENDATION 재색인 명령을 안내한다. 챗봇 스택의 사용되지 않는 MinimumScore 파라미터는 제거했다. 검색 임계값은 카탈로그 배포에서 지정한다.

두 스크립트와 템플릿 계약은 scripts/tests/Test-SearchDeploymentScripts.ps1 및 각 -ValidateOnly 실행으로 확인한다. ValidateOnly는 실제 빌드·업로드·배포·문서 보정을 수행하지 않는다.

## 검색 제어 필드 소유권 이관

`searchable`, `searchBoostScore`는 CommerceCatalog 소유다. Product 도메인·요청·응답·DynamoDB 쓰기·카탈로그 Outbox 및 File의 비동기 상품 생성 경로에서 제거했다. 기존 클라이언트의 Product 요청에 남은 두 필드는 호환 목적으로 무시하며 신규 계약에는 포함하지 않는다. Emoji/MemeEmoji 자체의 기존 필드는 이번 Product 이관 범위에 포함하지 않지만 카탈로그 projection은 원본의 검색 제어 값을 신뢰하지 않는다.

새 카탈로그는 searchable=true, searchBoostScore=0으로 초기화하고 공개 가능 여부는 상태와 함께 판단한다. 원본 갱신은 searchable을 if_not_exists로만 초기화하며 기존 값과 부스트 점수를 덮어쓰지 않는다. 정책 위반 카탈로그는 원본 이벤트에서 갱신하지 않는다. 부스트는 임베딩 문서가 아닌 최신 카탈로그 DDB에서 읽으며 이번 변경은 필드 소유권 이관이다. 프로모션 시작·종료 연동 및 관련도와 부스트를 합친 정렬은 별도 정책 구현 대상이다.

기존 Product row의 두 속성은 코드 배포만으로 삭제되지 않는다. 관련 Product/File/Catalog writer를 먼저 배포하고 명시적인 상품 ID 목록으로 아래 도구를 dry-run한 후 적용한다. 전체 테이블 Scan은 실행하지 않는다. 기존 Catalog 제어 값은 보존하고 없는 값만 Product에서 이관하며 Product와 Catalog를 하나의 조건부 트랜잭션으로 처리한다. Catalog projection이 없는 상품은 삭제·이관하지 않고 보고한다.

```powershell
python scripts/migrate-product-catalog-search-controls.py --ids product-ids.txt --product-table <상품테이블> --catalog-table <카탈로그테이블> --region ap-northeast-2
# dry-run 결과를 확인한 뒤 같은 명령에 --apply를 추가한다. 별도 인증이면 --profile도 지정한다.
```

DynamoDB는 비키 속성을 테이블 스키마에 선언하지 않으므로 Product CloudFormation의 AttributeDefinitions/GSI에서 제거할 검색 제어 정의는 없다. Java infra 매핑과 저장된 row를 이관하며 Catalog CloudFormation에는 관리자 Lambda/version/alias/세션 인증 route/호출 권한/PATCH CORS를 추가한다. 배포와 실데이터 이관은 별도 실행 단계다.
