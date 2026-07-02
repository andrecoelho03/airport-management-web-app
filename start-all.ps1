# ============================================================
#  start-all.ps1
#  Inicia todos os microservicos em janelas PowerShell separadas
#  Corre a partir da raiz do projeto:
#    Dev : .\start-all.ps1            (React via 'pnpm dev' em :5173)
#    Prod: .\start-all.ps1 -Prod      (React empacotado em :8090/app)
# ============================================================

param([switch]$Prod)

$JAVA_HOME = "C:\Program Files\Java\jdk-21"
$ROOT      = Split-Path -Parent $MyInvocation.MyCommand.Path

# ------------------------------------------------------------
#  Credenciais do Eureka (Service Discovery)
# ------------------------------------------------------------
$EUREKA_USER     = "eureka"
$EUREKA_PASSWORD = "eureka"

# Linhas de ambiente partilhadas por todos os servicos
$EUREKA_ENV = @(
    "`$env:EUREKA_USER     = '$EUREKA_USER'",
    "`$env:EUREKA_PASSWORD = '$EUREKA_PASSWORD'"
)

# ------------------------------------------------------------
#  Credenciais do GitHub OAuth (login de passageiros)
#  Cria os OAuth Apps em: github.com -> Settings -> Developer settings -> OAuth Apps
#  Cada OAuth App so permite UMA callback URL, por isso ha duas apps:
#
#  App 1 -> api-gateway (React)
#    Homepage:  http://localhost:8080
#    Callback:  http://localhost:8080/login/oauth2/code/github
#
#  App 2 -> web-app (SSR)
#    Homepage:  http://localhost:8090
#    Callback:  http://localhost:8090/login/oauth2/code/github
# ------------------------------------------------------------
# App 1 - gateway / React (callback :8080)
$GITHUB_CLIENT_ID     = "Ov23lixBlm7FL1x2LTw2"
$GITHUB_CLIENT_SECRET = "af292d1bcc22d20158eee79f0406cf837ef8d004"

# App 2 - web-app / SSR (callback :8090)
$WEB_GITHUB_CLIENT_ID     = "Ov23li21689WcxtZUB2H"
$WEB_GITHUB_CLIENT_SECRET = "69a67f43da362831c8896d63eafb38848be6fc74"

function Start-Service {
    param(
        [string]   $Name,
        [string]   $Dir,
        [int]      $DelaySeconds = 0,
        [string[]] $ExtraEnv = @()
    )

    if ($DelaySeconds -gt 0) {
        Write-Host "Aguardando $DelaySeconds s antes de arrancar $Name..." -ForegroundColor DarkYellow
        Start-Sleep -Seconds $DelaySeconds
    }

    # Escreve script temporario para evitar problemas de escaping com \bin
    $tmpScript = [System.IO.Path]::GetTempFileName() -replace '\.tmp$', '.ps1'

    $lines = @(
        "`$env:JAVA_HOME = '$JAVA_HOME'",
        "`$env:PATH = `$env:JAVA_HOME + '\bin;' + `$env:PATH"
    )

    # Injeta variaveis de ambiente extra (ex: GitHub OAuth)
    foreach ($envLine in $ExtraEnv) {
        $lines += $envLine
    }

    $lines += @(
        "Set-Location '$Dir'",
        "Write-Host '========================================' -ForegroundColor Cyan",
        "Write-Host '  $Name' -ForegroundColor Cyan",
        "Write-Host '========================================' -ForegroundColor Cyan",
        "mvn spring-boot:run",
        "Write-Host ''",
        "Write-Host '$Name terminou. Prima ENTER para fechar.' -ForegroundColor Yellow",
        "Read-Host"
    )

    Set-Content -Path $tmpScript -Value $lines -Encoding UTF8
    Start-Process powershell -ArgumentList "-NoExit", "-ExecutionPolicy", "Bypass", "-File", $tmpScript -WindowStyle Normal
    Write-Host "  -> $Name iniciado" -ForegroundColor Green
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  Airport Management System - Start All" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# 1. Service Discovery (tem de ser o primeiro)
Start-Service -Name "discovery-server (8761)" -Dir "$ROOT\discovery-server" -ExtraEnv $EUREKA_ENV

Write-Host "A aguardar 20 s para o Eureka ficar pronto..." -ForegroundColor Yellow
Start-Sleep -Seconds 20

# 2. Servicos de negocio (arrancam todos ao mesmo tempo para poupar tempo)
Start-Service -Name "auth-service      (8086)" -Dir "$ROOT\auth-service"      -ExtraEnv $EUREKA_ENV
Start-Service -Name "airline-service   (8081)" -Dir "$ROOT\airline-service"   -ExtraEnv $EUREKA_ENV
Start-Service -Name "passenger-service (8085)" -Dir "$ROOT\passenger-service" -ExtraEnv $EUREKA_ENV
Start-Service -Name "flight-service    (8084)" -Dir "$ROOT\flight-service"    -ExtraEnv $EUREKA_ENV
Start-Service -Name "booking-service   (8083)" -Dir "$ROOT\booking-service"   -ExtraEnv $EUREKA_ENV
Start-Service -Name "baggage-service   (8082)" -Dir "$ROOT\baggage-service"   -ExtraEnv $EUREKA_ENV

# 3. Espera que os servicos compilem e registem no Eureka (Maven demora ~60s na primeira vez)
Write-Host "A aguardar 45 s para os servicos compilarem e registarem no Eureka..." -ForegroundColor Yellow
Write-Host "  (podes ver o progresso em http://localhost:8761)" -ForegroundColor DarkYellow

# Conta regressiva a cada 10 segundos
for ($i = 45; $i -gt 0; $i -= 10) {
    Write-Host "  $i segundos restantes..." -ForegroundColor DarkYellow
    Start-Sleep -Seconds 10
}

# Env do gateway: Eureka + GitHub, e em producao tambem o redirect do OAuth
$gatewayEnv = $EUREKA_ENV + @(
    "`$env:GITHUB_CLIENT_ID     = '$GITHUB_CLIENT_ID'",
    "`$env:GITHUB_CLIENT_SECRET = '$GITHUB_CLIENT_SECRET'"
)
if ($Prod) {
    $gatewayEnv += "`$env:OAUTH2_SUCCESS_REDIRECT_URI = 'http://localhost:8090/app/oauth2/callback'"
    Write-Host "  (modo PROD: OAuth volta para http://localhost:8090/app/oauth2/callback)" -ForegroundColor Magenta
}
Start-Service -Name "api-gateway       (8080)" -Dir "$ROOT\api-gateway" -ExtraEnv $gatewayEnv

Write-Host "A aguardar 20 s para o gateway arrancar..." -ForegroundColor Yellow
Start-Sleep -Seconds 20

# Web-app usa a App 2 do GitHub (callback :8090) - credenciais diferentes do gateway
Start-Service -Name "web-app           (8090)" -Dir "$ROOT\web-app" -ExtraEnv ($EUREKA_ENV + @(
    "`$env:GITHUB_CLIENT_ID     = '$WEB_GITHUB_CLIENT_ID'",
    "`$env:GITHUB_CLIENT_SECRET = '$WEB_GITHUB_CLIENT_SECRET'"
))

Write-Host ""
Write-Host "Todos os processos arrancaram!" -ForegroundColor Green
Write-Host "  Eureka:   http://localhost:8761" -ForegroundColor Cyan
Write-Host "  Gateway:  http://localhost:8080" -ForegroundColor Cyan
Write-Host "  Web App:  http://localhost:8090" -ForegroundColor Cyan
if ($Prod) {
    Write-Host "  React (prod): http://localhost:8090/app" -ForegroundColor Cyan
    Write-Host "  SSR  (prod):  http://localhost:8090/web" -ForegroundColor Cyan
} else {
    Write-Host "  React (dev): corre 'pnpm dev' em react-client -> http://localhost:5173" -ForegroundColor DarkYellow
}
Write-Host ""
Write-Host "IMPORTANTE: Aguarda que todos os servicos apareçam em http://localhost:8761" -ForegroundColor Yellow
Write-Host "            antes de testar o login!" -ForegroundColor Yellow
Write-Host ""



#Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass; .\start-all.ps1
