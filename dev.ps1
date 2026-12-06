# Lance la base PostGIS, le back (Spring Boot, :8080) et le front (Angular, :4200).
# Usage : .\dev.ps1            -> base + back + front
#         .\dev.ps1 -SansDb    -> back + front (base déjà démarrée)
param([switch]$SansDb)

$racine = $PSScriptRoot

if (-not $SansDb) {
    Write-Host "Démarrage de la base PostGIS..."
    docker compose -f "$racine\db\docker-compose.yml" up -d
    if ($LASTEXITCODE -ne 0) { throw "Échec du démarrage de la base (Docker lancé ?)" }
}

Write-Host "Démarrage du back (http://localhost:8080)..."
Start-Process powershell -WorkingDirectory "$racine\back" -ArgumentList '-NoExit', '-Command', '$Host.UI.RawUI.WindowTitle = "carte - back"; .\mvnw.cmd spring-boot:run'

Write-Host "Démarrage du front (http://localhost:4200)..."
Start-Process powershell -WorkingDirectory "$racine\front" -ArgumentList '-NoExit', '-Command', '$Host.UI.RawUI.WindowTitle = "carte - front"; npm start'

Write-Host "Back et front lancés dans deux fenêtres. Fermez-les (ou Ctrl+C) pour arrêter."
