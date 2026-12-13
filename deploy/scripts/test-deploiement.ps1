# Execute les tests de validation (securite + performance) et ecrit les preuves dans docs/preuves/.
# Prerequis : Nginx demarre, backend demarre.
$root   = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$out    = Join-Path $root 'docs\preuves'
New-Item -ItemType Directory -Force $out | Out-Null
$https  = 'https://localhost:8443'
$http   = 'http://localhost:8000'
$report = Join-Path $out 'resultats-tests.txt'
"Tests de validation du deploiement - $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')" | Set-Content $report -Encoding utf8

function Section($titre) { "`r`n==== $titre ====" | Add-Content $report -Encoding utf8; Write-Host $titre -ForegroundColor Cyan }
function Log($txt)       { $txt | Add-Content $report -Encoding utf8 }

Section "S1a. Redirection HTTP -> HTTPS (attendu : 301 + Location https)"
Log ((curl.exe -s -I $http/login/) -join "`r`n")

Section "S1b. Versions TLS (attendu : TLS 1.2 et 1.3 acceptes, TLS 1.1 refuse)"
$ossl = (Get-Command openssl -ErrorAction SilentlyContinue).Source
if (-not $ossl) { $ossl = 'C:\Program Files\Git\usr\bin\openssl.exe' }
foreach ($v in 'tls1_1','tls1_2','tls1_3') {
    $res = "" | & $ossl s_client -connect localhost:8443 "-$v" 2>&1 | Select-String -Pattern 'Protocol  :|Protocol:|alert|handshake failure|no protocols' | Select-Object -First 1
    Log ("{0} -> {1}" -f $v, $(if ($res) { $res.Line.Trim() } else { 'refuse / pas de reponse' }))
}

Section "S3. Signature masquee + en-tetes de securite (page d'accueil)"
Log ((curl.exe -s -k -I $https/login/) -join "`r`n")

Section "S6. Fichiers sensibles (attendu : 404)"
foreach ($p in '/.env','/.git/config','/application.properties','/pom.xml','/server.log','/actuator/health','/.idea/misc.xml') {
    Log ("{0,-28} -> HTTP {1}" -f $p, (curl.exe -s -k -o NUL -w '%{http_code}' "$https$p"))
}

Section "S7. Endpoints IA non exposes (attendu : 403)"
Log ("/api/ai/planning -> HTTP " + (curl.exe -s -k -o NUL -w '%{http_code}' "$https/api/ai/planning"))

Section "S4. Methodes HTTP interdites (attendu : 405)"
Log ("TRACE -> HTTP " + (curl.exe -s -k -o NUL -w '%{http_code}' -X TRACE "$https/"))
Log ("CONNECT -> HTTP " + (curl.exe -s -k -o NUL -w '%{http_code}' -X CONNECT "$https/"))

Section "S2. Rate limiting sur /api/auth/login (20 tentatives rapides, mauvais mot de passe)"
$body = Join-Path $env:TEMP 'olive-login-test.json'
[System.IO.File]::WriteAllText($body, '{"email":"test@test.tn","password":"mauvais"}')
$codes = 1..20 | ForEach-Object {
    curl.exe -s -k -o NUL -w '%{http_code}' -X POST -H 'Content-Type: application/json' --data-binary "@$body" "$https/api/auth/login"
}
Remove-Item $body -ErrorAction SilentlyContinue
Log ("Codes recus : " + ($codes -join ' '))
Log ("  401 (accepte, mauvais mot de passe) : " + ($codes | Where-Object { $_ -eq '401' }).Count)
Log ("  429 (bloque par le rate limiting)   : " + ($codes | Where-Object { $_ -eq '429' }).Count)

Section "Fonctionnement : l'API repond a travers le proxy (attendu : 401 sans jeton)"
Log ("GET /api/verger sans jeton -> HTTP " + (curl.exe -s -k -o NUL -w '%{http_code}' "$https/api/verger"))

Section "P1. Compression gzip"
$js = (Get-ChildItem (Join-Path $root 'OliveRAR-Front\dist\OliveRAR\browser') -Filter 'main-*.js' | Select-Object -First 1).Name
$brut = curl.exe -s -k -H 'Accept-Encoding: identity' -o NUL -w '%{size_download}' "$https/$js"
$gz   = curl.exe -s -k -H 'Accept-Encoding: gzip'     -o NUL -w '%{size_download}' "$https/$js"
Log ("Fichier $js : sans compression = $brut octets ; avec gzip = $gz octets")
Log ((curl.exe -s -k -I -H 'Accept-Encoding: gzip' "$https/$js") -join "`r`n")

Section "P2. HTTP/2"
$alpn = "" | & $ossl s_client -connect localhost:8443 -alpn h2,http/1.1 2>&1 | Select-String 'ALPN protocol' | Select-Object -First 1
Log ("Negociation ALPN : " + $(if ($alpn) { $alpn.Line.Trim() } else { 'non disponible' }) + "   (h2 = HTTP/2)")

Section "P5. Cache navigateur (fichier a nom hache -> 1 an ; index -> no-cache)"
Log ("[$js]  " + ((curl.exe -s -k -I "$https/$js" | Select-String 'Cache-Control|Expires') -join ' | '))
Log ("[/login]  " + ((curl.exe -s -k -I "$https/login/" | Select-String 'Cache-Control') -join ' | '))

Section "Isolation du backend (attendu : 127.0.0.1:8080, pas 0.0.0.0)"
Log ((netstat -ano | Select-String ':8080\s.*LISTENING') -join "`r`n")

Write-Host "`nResultats ecrits dans $report" -ForegroundColor Green
