param(
  [ValidateSet("dev", "prod")]
  [string]$deployEnv = "dev"
)

Set-Location "C:\Users\user\intellij-workspace\multi-module-project"

$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
# 미커밋 수정도 CloudFormation의 Lambda Code 변경으로 인식하도록 매 배포마다 새 S3 키를 사용한다.
$deploymentNonce = [DateTime]::UtcNow.ToString("yyyyMMddHHmmssfff")
$scope = "manual/$(git rev-parse --short HEAD)/$deploymentNonce"
$artifactKey = "snapshots/lambda/lambda-meme-emoji-adapters/$scope/lambda-meme-emoji-adapters.jar"
$templatePath = Join-Path $env:TEMP "meme-emoji-$deployEnv-cfn.yml"

$templateBody = Get-Content -LiteralPath "infra/cfn/memeemoji/memeemoji.yml" -Raw
$templateBody = [regex]::Replace($templateBody, '[\u0085\u2028\u2029]', "`n")
$templateBody = [regex]::Replace($templateBody, '[^\x00-\x7F]', '?')
Set-Content -LiteralPath $templatePath -Value $templateBody -Encoding ascii

function Get-StackOutput {
  param([string]$StackName, [string]$OutputKey)

  $value = aws cloudformation describe-stacks --stack-name $StackName --query "Stacks[0].Outputs[?OutputKey=='$OutputKey'].OutputValue | [0]" --output text --region $region
  if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($value) -or $value -eq "None") {
    throw "Missing CloudFormation output: $StackName / $OutputKey"
  }
  return $value
}

$sessionAuthorizerArn = Get-StackOutput "memeowhub-user-$deployEnv" "SessionAuthorizerArn"
$usersTableName = Get-StackOutput "memeowhub-user-$deployEnv" "UserTableName"
$commerceCatalogTableName = Get-StackOutput "memeowhub-commerce-catalog-$deployEnv" "CommerceCatalogTableName"
$commerceCatalogOutboxTableName = Get-StackOutput "memeowhub-commerce-catalog-$deployEnv" "CommerceCatalogOutboxTableName"
$emojisTableName = Get-StackOutput "memeowhub-emoji-$deployEnv" "EmojiTableName"
$commerceMetricTableName = Get-StackOutput "memeowhub-commerce-metric-$deployEnv" "CommerceMetricTableName"

& .\gradlew.bat :meme-emoji:adapters:lambda:shadowJar -x test -x javadoc --no-daemon
if ($LASTEXITCODE -ne 0) { throw "Meme Emoji Lambda shadow JAR build failed" }

$jar = Get-ChildItem "meme-emoji\adapters\lambda\build\libs\*-all.jar" | Select-Object -First 1 -ExpandProperty FullName
if ([string]::IsNullOrWhiteSpace($jar)) { throw "Meme Emoji shadow JAR was not found" }

aws s3 cp $jar "s3://$artifactBucket/$artifactKey" --region $region
if ($LASTEXITCODE -ne 0) { throw "Meme Emoji JAR upload failed" }

aws s3api head-object --bucket $artifactBucket --key $artifactKey --region $region
if ($LASTEXITCODE -ne 0) { throw "Meme Emoji artifact verification failed" }

aws cloudformation validate-template --template-body "file://$templatePath" --region $region
if ($LASTEXITCODE -ne 0) { throw "Meme Emoji CloudFormation template validation failed" }

aws cloudformation deploy `
  --stack-name "memeowhub-meme-emoji-$deployEnv" `
  --template-file $templatePath `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $region `
  --parameter-overrides `
    DeployEnv=$deployEnv `
    ArtifactBucket=$artifactBucket `
    ArtifactKey=$artifactKey `
    SessionAuthorizerArn=$sessionAuthorizerArn `
    UsersTableName=$usersTableName `
    CommerceCatalogTableName=$commerceCatalogTableName `
    CommerceCatalogOutboxTableName=$commerceCatalogOutboxTableName `
    EmojisTableName=$emojisTableName `
    CommerceMetricTableName=$commerceMetricTableName `
    CreateApiMapping=true

if ($LASTEXITCODE -ne 0) { throw "Meme Emoji CloudFormation deploy failed" }
