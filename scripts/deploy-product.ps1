Set-Location "C:\Users\user\intellij-workspace\multi-module-project"

# 0) 공통 환경 변수 선언
$deployEnv = "dev"
$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$scope = "manual/$(git rev-parse --short HEAD)"
$productVersionNonce = [DateTime]::UtcNow.ToString("yyyyMMddHHmmssfff")
$lambdaBase = "s3://$artifactBucket/snapshots"

$legacyArtifactKey = "snapshots/lambda/lambda-product-adapters/$scope/lambda-product-adapters.jar"
$crudArtifactKey = "snapshots/lambda/lambda-product-crud/$scope/lambda-product-crud.jar"
$queryArtifactKey = "snapshots/lambda/lambda-product-query/$scope/lambda-product-query.jar"
$streamEventArtifactKey = "snapshots/lambda/lambda-product-stream-event/$scope/lambda-product-stream-event.jar"
$consumerEventArtifactKey = "snapshots/lambda/lambda-product-consumer-event/$scope/lambda-product-consumer-event.jar"

$authStackName = "memeowhub-auth-$deployEnv"
$inventoryStackName = "memeowhub-inventory-$deployEnv"
$notificationStackName = "memeowhub-notification-$deployEnv"
$fileStackName = "memeowhub-file-$deployEnv"
$commerceCatalogStackName = "memeowhub-commerce-catalog-$deployEnv"

function Get-StackOutput {
  param(
    [string]$StackName,
    [string]$OutputKey
  )

  $value = aws cloudformation describe-stacks `
    --stack-name $StackName `
    --query "Stacks[0].Outputs[?OutputKey=='$OutputKey'].OutputValue | [0]" `
    --output text `
    --region $region

  if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($value) -or $value -eq "None") {
    throw "Missing CloudFormation output: $StackName / $OutputKey"
  }

  return $value
}

# 1) Resolve dependent-stack values
$cognitoClientId = Get-StackOutput $authStackName "UserPoolClientId"
$cognitoUserPoolId = Get-StackOutput $authStackName "UserPoolId"

$inventoryTableName = Get-StackOutput $inventoryStackName "InventoryTableName"

$notificationTableName = Get-StackOutput $notificationStackName "NotificationTableName"
$notificationOutboxQueueUrl = Get-StackOutput $notificationStackName "NotificationOutboxQueueUrl"

$fileTableName = Get-StackOutput $fileStackName "FilesTableName"
$fileOutboxTableName = Get-StackOutput $fileStackName "FileOutboxTableName"
$privateBucketName = Get-StackOutput $fileStackName "PrivateBucketOutputName"
$publicBucketName = Get-StackOutput $fileStackName "PublicBucketOutputName"
$commerceCatalogOutboxTableName = Get-StackOutput $commerceCatalogStackName "CommerceCatalogOutboxTableName"

# product.yml / product deployment workflow defaults
$productsTableName = "memeowhub-products-$deployEnv"
$productOutboxTableName = "memeowhub-products-outbox"
$usersTableName = "memeowhub-users-$deployEnv"
$commerceMetricTableName = "memeowhub-commerce-metric-$deployEnv"
$notificationOutboxTableName = "memeowhub-notifications-outbox"

# 2) Build product fat JARs
# settings.gradle project rename 기준 경로
& .\gradlew.bat `
  :product:adapters:lambda-product-adapters:shadowJar `
  :product:adapters:lambda-product-crud:shadowJar `
  :product:adapters:lambda-product-query:shadowJar `
  :product:adapters:lambda-product-stream-event:shadowJar `
  :product:adapters:lambda-product-consumer-event:shadowJar `
  -x test `
  -x javadoc `
  --no-daemon

if ($LASTEXITCODE -ne 0) {
  throw "Product Lambda shadow JAR build failed"
}

$legacyJar = Get-ChildItem "product\adapters\lambda\build\libs\*-all.jar" |
  Select-Object -First 1 -ExpandProperty FullName

$crudJar = Get-ChildItem "product\adapters\lambda-crud\build\libs\*-all.jar" |
  Select-Object -First 1 -ExpandProperty FullName

$queryJar = Get-ChildItem "product\adapters\lambda-query\build\libs\*-all.jar" |
  Select-Object -First 1 -ExpandProperty FullName

$streamEventJar = Get-ChildItem "product\adapters\lambda-stream-event\build\libs\*-all.jar" |
  Select-Object -First 1 -ExpandProperty FullName

$consumerEventJar = Get-ChildItem "product\adapters\lambda-consumer-event\build\libs\*-all.jar" |
  Select-Object -First 1 -ExpandProperty FullName

# 3) Upload five Lambda artifacts
aws s3 cp $legacyJar "s3://$artifactBucket/$legacyArtifactKey" --region $region
if ($LASTEXITCODE -ne 0) { throw "Product legacy JAR upload failed" }

aws s3 cp $crudJar "s3://$artifactBucket/$crudArtifactKey" --region $region
if ($LASTEXITCODE -ne 0) { throw "Product CRUD JAR upload failed" }

aws s3 cp $queryJar "s3://$artifactBucket/$queryArtifactKey" --region $region
if ($LASTEXITCODE -ne 0) { throw "Product query JAR upload failed" }

aws s3 cp $streamEventJar "s3://$artifactBucket/$streamEventArtifactKey" --region $region
if ($LASTEXITCODE -ne 0) { throw "Product stream-event JAR upload failed" }

aws s3 cp $consumerEventJar "s3://$artifactBucket/$consumerEventArtifactKey" --region $region
if ($LASTEXITCODE -ne 0) { throw "Product consumer-event JAR upload failed" }

$artifactKeys = @(
  $legacyArtifactKey,
  $crudArtifactKey,
  $queryArtifactKey,
  $streamEventArtifactKey,
  $consumerEventArtifactKey
)

foreach ($artifactKey in $artifactKeys) {
  aws s3api head-object `
    --bucket $artifactBucket `
    --key $artifactKey `
    --region $region

  if ($LASTEXITCODE -ne 0) {
    throw "Uploaded Product artifact verification failed: $artifactKey"
  }
}

# 4) Validate and deploy product CloudFormation
aws cloudformation validate-template `
  --template-body "file://infra/cfn/product/product.yml" `
  --region $region

if ($LASTEXITCODE -ne 0) {
  throw "Product CloudFormation template validation failed"
}

aws cloudformation deploy `
  --stack-name "memeowhub-product-$deployEnv" `
  --template-file "infra/cfn/product/product.yml" `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $region `
  --parameter-overrides `
    DeployEnv=$deployEnv `
    ArtifactBucket=$artifactBucket `
    ArtifactKey=$legacyArtifactKey `
    CrudArtifactKey=$crudArtifactKey `
    QueryArtifactKey=$queryArtifactKey `
    StreamEventArtifactKey=$streamEventArtifactKey `
    ConsumerEventArtifactKey=$consumerEventArtifactKey `
    CognitoClientId=$cognitoClientId `
    CognitoUserPoolId=$cognitoUserPoolId `
    ProductsTableName=$productsTableName `
    ProductOutboxTableName=$productOutboxTableName `
    InventoryTableName=$inventoryTableName `
    UsersTableName=$usersTableName `
    CreateProductVersionNonce=$productVersionNonce `
    CommerceCatalogOutboxTableName=$commerceCatalogOutboxTableName `
    CommerceMetricTableName=$commerceMetricTableName `
    FileTableName=$fileTableName `
    FileOutboxTableName=$fileOutboxTableName `
    PrivateBucketName=$privateBucketName `
    PublicBucketName=$publicBucketName `
    NotificationTableName=$notificationTableName `
    NotificationOutboxTableName=$notificationOutboxTableName `
    NotificationOutboxQueueUrl=$notificationOutboxQueueUrl `
    CreateCustomDomainMapping="true" `
    ApiCustomDomainName="api.prod.memeowhub.com"

if ($LASTEXITCODE -ne 0) {
  throw "Product CloudFormation deploy failed"
}
