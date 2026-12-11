# Spring imports the local .env file from application.properties.
Remove-Item Env:GOOGLE_API_KEY -ErrorAction SilentlyContinue

if (-not $env:USERPROFILE) {
    throw "USERPROFILE is not set; Maven needs your Windows user directory."
}

$mavenRepository = Join-Path $env:USERPROFILE ".m2\repository"
$mavenArguments = @(
    "-Duser.home=$env:USERPROFILE",
    "-Dmaven.repo.local=$mavenRepository",
    "spring-boot:run"
)

mvn @mavenArguments
