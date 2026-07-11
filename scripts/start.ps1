# SV Logics — Quick Start (Windows PowerShell)
# Run with: .\scripts\start.ps1

$ErrorActionPreference = "Stop"

Write-Host ""
Write-Host "  SV Logics — E-Learning Platform" -ForegroundColor Cyan
Write-Host "  Phase 1 MVP Quick Start" -ForegroundColor Cyan
Write-Host ""

# Check Docker
try {
    docker info | Out-Null
} catch {
    Write-Host "ERROR: Docker is not running. Please start Docker Desktop." -ForegroundColor Red
    exit 1
}

# Setup .env
if (-not (Test-Path ".env")) {
    Write-Host "Creating .env from .env.example..." -ForegroundColor Yellow
    Copy-Item ".env.example" ".env"
    
    # Auto-generate JWT secret
    $jwtSecret = -join ((1..64) | ForEach-Object { [System.Convert]::ToString([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(1)[0], 16).PadLeft(2,'0') })
    (Get-Content ".env") -replace "CHANGE_ME_USE_STRONG_RANDOM_SECRET_AT_LEAST_256_BITS", $jwtSecret | Set-Content ".env"
    
    Write-Host "✅ .env created with auto-generated JWT_SECRET" -ForegroundColor Green
    Write-Host "   → Review .env and change POSTGRES_PASSWORD and INTERNAL_SERVICE_SECRET" -ForegroundColor Yellow
    Write-Host ""
}

# Start the stack
Write-Host "Starting SV Logics stack (first run takes 3-5 minutes)..." -ForegroundColor Cyan
docker compose up -d

Write-Host ""
Write-Host "Waiting for API Gateway..." -ForegroundColor Cyan
$attempts = 0
while ($attempts -lt 30) {
    try {
        $response = Invoke-WebRequest -Uri "http://localhost:8080/actuator/health" -UseBasicParsing -TimeoutSec 5 -ErrorAction SilentlyContinue
        if ($response.StatusCode -eq 200) {
            Write-Host "✅ API Gateway is ready" -ForegroundColor Green
            break
        }
    } catch {}
    Start-Sleep -Seconds 5
    $attempts++
    Write-Host "  Waiting..." -ForegroundColor DarkGray
}

Write-Host ""
Write-Host "============================================" -ForegroundColor Green
Write-Host "  SV Logics is running!" -ForegroundColor Green
Write-Host "============================================" -ForegroundColor Green
Write-Host ""
Write-Host "  Main Website:   http://localhost:5173" -ForegroundColor Cyan
Write-Host "  Admin Console:  http://localhost:5174" -ForegroundColor Cyan
Write-Host "  API Gateway:    http://localhost:8080" -ForegroundColor Cyan
Write-Host "  Eureka:         http://localhost:8761" -ForegroundColor Cyan
Write-Host ""
Write-Host "  To create an admin user:" -ForegroundColor Yellow
Write-Host "  1. Sign up at http://localhost:5173/signup"
Write-Host "  2. Run: docker compose exec postgres psql -U svlogics -d authdb -c `"UPDATE users SET role='SUPER_ADMIN' WHERE email='your@email.com';`""
Write-Host ""
Write-Host "  Stop:  docker compose down" -ForegroundColor DarkGray
Write-Host "  Logs:  docker compose logs -f" -ForegroundColor DarkGray
Write-Host ""
