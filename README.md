# OliveRAR — Gestion d'une coopérative oléicole

Plateforme de suivi de la récolte des olives : vergers, collectes, tournées, ressources logistiques,
récoltes, notifications, communauté et assistant IA.

| Partie | Dossier | Technos |
|---|---|---|
| Backend | `OliveRAR-Backend` | Spring Boot 3.5, Java 21+, MongoDB, JWT, Cloudinary, PDF (OpenHTMLtoPDF) |
| Frontend | `OliveRAR-Front` | Angular 21, Angular Material, Leaflet, FullCalendar |

## Prérequis
- **JDK 21 ou plus** (testé avec 22). Vérifier `java -version` ; sinon définir `JAVA_HOME`.
- **MongoDB** en local sur `127.0.0.1:27017` (la base `olive_db` se crée toute seule).
- **Node.js + npm** compatibles Angular 21.
- Optionnel : un compte **Cloudinary** (images), un compte Gmail avec mot de passe d'application (mot de passe oublié), **n8n** (chatbot).

## Configuration du backend
Copier le modèle puis le remplir (le fichier `.env` est ignoré par Git) :

```powershell
cd OliveRAR-Backend
Copy-Item .env.example .env
```

| Variable | Rôle | Obligatoire |
|---|---|---|
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Envoi des images (profil, communauté) — console.cloudinary.com → API Keys | pour les images |
| `JWT_SECRET` | Secret de signature (≥ 64 caractères). Vide = clé de développement | en production |
| `JWT_EXPIRATION_MS` | Durée du jeton (défaut 24 h) | non |
| `AI_API_KEY` | Clé que n8n envoie dans l'en-tête `X-API-KEY` vers `/api/ai/**`. Vide = accès refusé | pour n8n |
| `N8N_WEBHOOK_URL` | Webhook du chatbot | pour le chat |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | SMTP pour « mot de passe oublié » | pour l'e-mail |
| `CORS_ALLOWED_ORIGINS` | Origines autorisées (défaut `http://localhost:4200`) | non |
| `MONGODB_URI`, `SERVER_PORT`, `LOG_LEVEL` | Base, port (8080), niveau de logs | non |

> Supprimez du `.env` les lignes laissées vides dont vous n'avez pas besoin.

## Lancer
```powershell
# 1. MongoDB démarré, puis le backend (depuis OliveRAR-Backend, pour que .env soit lu)
cd OliveRAR-Backend
.\mvnw.cmd spring-boot:run

# 2. Le frontend (autre terminal)
cd OliveRAR-Front
npm install
npm start
```
Ouvrir **http://localhost:4200**. Le backend écoute sur **http://localhost:8080**
(si le port est pris, voir `SERVER_PORT` et `src/environments/environment.ts`).

## Comptes de test
Créer un compte par rôle (idempotent, n'écrase aucun compte existant) :

```powershell
cd OliveRAR-Backend
mongosh olive_db src/main/resources/seed_users.js
```

| Rôle | E-mail | Mot de passe |
|---|---|---|
| Responsable coopérative | ag1@cooperative.tn | `Test@1234` |
| Agriculteur | ag2@cooperative.tn | `Test@1234` |
| Responsable logistique | ag3@cooperative.tn | `Test@1234` |
| Chef de récolte | ag4@cooperative.tn | `Test@1234` |
| Ouvrier | ouv1@cooperative.tn | `Test@1234` |

**Développement uniquement.** Les types de ressources et unités de démonstration se chargent avec
`mongosh olive_db src/main/resources/seed_logistique.js`.

L'inscription publique (`/create-account`) crée toujours un **agriculteur**. Les autres rôles sont
créés par le responsable coopérative (page *Utilisateurs*).

## Rôles et accès
| Rôle | Espace | Principales actions |
|---|---|---|
| Responsable coopérative | `/responsable` | tableau de bord, utilisateurs, collectes, tournées, ressources, journal |
| Agriculteur | `/agriculteur` | vergers, signalements, communauté, notifications |
| Responsable logistique | `/responsable-logistique` | ressources, collectes, tournées, affectations |
| Chef de récolte | `/chef-recolte` | collectes assignées, récolte, pointage des ouvriers |
| Ouvrier | `/ouvrier` | profil (pas de données métier exposées pour l'instant) |

## Tests
```powershell
cd OliveRAR-Backend
.\mvnw.cmd test
```
Couvre l'authentification (inscription, connexion, JWT, mot de passe oublié) et la gestion des erreurs
(403/400/404/500). Le test de démarrage du contexte nécessite MongoDB démarré.

## Chatbot IA (optionnel)
Le frontend appelle `POST /api/chat`, le backend relaie vers un workflow **n8n** (`N8N_WEBHOOK_URL`).
n8n lit les données via `/api/ai/**` : ajouter l'en-tête `X-API-KEY` (valeur de `AI_API_KEY`) dans ses nœuds HTTP.

## Dépannage
- `release version 21 not supported` → mauvais JDK : `$env:JAVA_HOME = "C:\Program Files\Java\jdk-22"`.
- `Port 8080 was already in use` → arrêter l'autre service ou définir `SERVER_PORT` (et l'URL du front).
- `key byte array is 0 bits` → `JWT_SECRET=` vide dans `.env` (corrigé : clé de dev utilisée).
- Images qui ne s'envoient pas → vérifier les 3 variables Cloudinary et relancer depuis `OliveRAR-Backend`.
