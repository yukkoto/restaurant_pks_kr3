$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
if (Test-Path .env) { Write-Host ".env уже существует. Изменения не внесены."; exit 0 }
function Random-Value([int]$Length) {
  $bytes = New-Object byte[] $Length
  $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
  try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
  return [Convert]::ToBase64String($bytes)
}
$dbSecret = Random-Value 32
$jwtValue = Random-Value 48
$adminSecret = "Study1!" + (Random-Value 24)
@"
POSTGRES_DB=restaurant
POSTGRES_USER=restaurant_app
POSTGRES_PASSWORD=$dbSecret
JWT_SECRET_BASE64=$jwtValue
BOOTSTRAP_ADMIN_EMAIL=admin@restaurant.local
BOOTSTRAP_ADMIN_PASSWORD=$adminSecret
APP_PORT=8080
POSTGRES_PORT=55434
CORS_ALLOWED_ORIGINS=http://localhost:8080
COOKIE_SECURE=false
PERMANENT_DELETE_ENABLED=false
APP_DEMO_DATA=true
FLYWAY_BASELINE_ON_MIGRATE=false
"@ | Set-Content -Encoding ASCII .env
Write-Host "Создан .env. Временный пароль администратора находится в этом файле."
