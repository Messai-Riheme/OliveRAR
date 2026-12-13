# Preuves de validation du déploiement

Toutes les captures sont générées par `deploy/scripts/capture-preuves.mjs` (Edge headless sur
`https://localhost:8443`) à partir de résultats réels : `deploy/scripts/test-deploiement.ps1`
écrit `resultats-tests.txt`, le script de capture le met en images.

## Application déployée derrière Nginx (HTTPS)
| Capture | Ce qu'elle montre |
|---|---|
| `captures/01-login.png` | Page de connexion servie en HTTPS |
| `captures/02-coop-dashboard.png` | Tableau de bord du responsable coopérative |
| `captures/03-coop-carte-vergers.png` | Carte Leaflet des vergers (OpenStreetMap) |
| `captures/04-coop-utilisateurs.png` | Gestion des utilisateurs |
| `captures/05-coop-collectes.png` | Collectes |
| `captures/06-coop-tournees.png` | Tournées |
| `captures/07-coop-unites-ressources.png` | Unités logistiques |
| `captures/08-coop-journal-activites.png` | Journal d'activité |
| `captures/09-agriculteur-vergers.png` | Espace agriculteur |
| `captures/10-agriculteur-communaute.png` | Communauté |
| `captures/11-logistique-tournees.png` | Espace responsable logistique |
| `captures/12-chef-recolte-collectes.png` | Espace chef de récolte |
| `captures/13-ouvrier-profil.png` | Espace ouvrier (profil) |

## Sécurité
| Mesure | Capture |
|---|---|
| S1 Redirection HTTP→HTTPS (301) | `captures/30-test-s1a.png` |
| S1 TLS 1.2/1.3 seulement, TLS 1.1 refusé | `captures/31-test-s1b.png` |
| S3 Version masquée + en-têtes de sécurité | `captures/32-test-s3.png` |
| S6 Fichiers sensibles bloqués (404) | `captures/33-test-s6.png` |
| S7 `/api/ai` non exposé (403) | `captures/34-test-s7.png` |
| S4 Méthodes TRACE/CONNECT refusées (405) | `captures/35-test-s4.png` |
| S2 Rate limiting (429 après 6 tentatives) | `captures/36-test-s2.png` |
| API joignable via le proxy (401 sans jeton) | `captures/37-test-fonctionnement…png` |
| Backend isolé sur 127.0.0.1 | `captures/41-test-isolation…png` |

## Performance
| Mesure | Capture |
|---|---|
| P1 Compression gzip (19 896 → 6 096 octets) | `captures/38-test-p1.png` |
| P2 HTTP/2 (ALPN h2) | `captures/39-test-p2.png` |
| P5 Cache navigateur 1 an / index no-cache | `captures/40-test-p5.png` |
| HTTP/2, TLS 1.3, gzip et cache vus par le navigateur | `captures/20-navigateur-h2-tls-gzip-cache.png` |

Journal brut : `resultats-tests.txt`.
