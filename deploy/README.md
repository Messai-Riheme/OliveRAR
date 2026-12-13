# Déploiement local derrière Nginx (reverse proxy)

```
Navigateur ──HTTPS :8443──► Nginx ──HTTP──► API Spring Boot (127.0.0.1:8080) ──► MongoDB (127.0.0.1:27017)
              (HTTP :8000 ─301─►)   └────► fichiers statiques Angular (OliveRAR-Front/dist/OliveRAR/browser)
```

Seul Nginx est exposé. Le backend n'écoute que sur la boucle locale (`server.address=127.0.0.1`),
MongoDB aussi. Le front est servi en statique ; l'API est appelée en chemin relatif `/api/...`
(même origine, donc pas de CORS en production).

## Fichiers
| Fichier | Rôle |
|---|---|
| `nginx/conf/nginx.conf` | Configuration principale (TLS, rate limiting, cache, gzip, proxy) |
| `nginx/conf/security-headers.conf` | En-têtes de sécurité (CSP, X-Frame-Options, ...) |
| `nginx/conf/proxy-api.conf` | Paramètres du reverse proxy vers l'API |
| `scripts/generate-cert.ps1` | Certificat TLS auto-signé pour `localhost` |
| `scripts/start-nginx.ps1` / `stop-nginx.ps1` | Démarrage / arrêt de Nginx |
| `scripts/test-deploiement.ps1` | Tests de validation → `docs/preuves/resultats-tests.txt` |

## Prérequis
Nginx pour Windows (testé avec 1.28.3 dans `C:\nginx-1.28.3` ; sinon définir `NGINX_HOME`),
JDK 21+, MongoDB, Node.js, OpenSSL (livré avec Git for Windows).

## Procédure
```powershell
# 1. Build du front en production (utilise environment.prod.ts : API en chemin relatif)
cd OliveRAR-Front; npm install; npm run build; cd ..

# 2. Backend (depuis OliveRAR-Backend, avec JDK 21+ ; MongoDB démarré)
cd OliveRAR-Backend; .\mvnw.cmd spring-boot:run      # dans un terminal dédié

# 3. Certificat + démarrage de Nginx (depuis la racine du dépôt)
.\deploy\scripts\generate-cert.ps1
.\deploy\scripts\start-nginx.ps1

# 4. Ouvrir  https://localhost:8443   (accepter l'avertissement : certificat auto-signé)
# 5. Valider
.\deploy\scripts\test-deploiement.ps1

# Arrêt
.\deploy\scripts\stop-nginx.ps1
```

## Ports
| Port | Usage |
|---|---|
| 8443 | HTTPS (point d'entrée) |
| 8000 | HTTP, redirigé en 301 vers HTTPS |
| 8080 | API Spring Boot, **localhost uniquement** |

Les ports 80/443 sont ici occupés par un service Apache déjà installé sur la machine ; d'où 8000/8443.
Pour utiliser 80/443 : arrêter l'autre service, puis remplacer `8000`/`8443` dans `nginx.conf`
(directives `listen` et `return 301`).

## Chatbot n8n
`/api/ai/**` est **bloqué par Nginx** (403) : n8n doit appeler le backend directement sur
`http://127.0.0.1:8080/api/ai/...` avec l'en-tête `X-API-KEY`.
