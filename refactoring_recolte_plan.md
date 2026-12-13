# 🚀 Plan de Refactoring : Gestion des Récoltes par Collecte

Ce document détaille la stratégie pour migrer la logique d'enregistrement des récoltes d'un modèle basé sur la **Tournée** vers un modèle basé sur la **Collecte**, avec agrégation dynamique.

---

## 🗺️ 2. Plan d'implémentation

### Phase 1 : Backend (Java & Spring Boot)
*   **Modification de l'Entité Recolte** :
    *   Remplacer le champ `tourId` par `collecteId`.
    *   Ajouter un index sur `collecteId` pour optimiser les recherches.
*   **Refactoring du Repository** :
    *   Supprimer `findByTourId` et créer `findByCollecteId`.
*   **Service de calcul (Aggregation Logic)** :
    *   Créer une méthode `getAggregatedRecolteByTour(String tourId)` :
        *   Récupérer la `Tournee` pour obtenir sa liste de `collecteIds`.
        *   Récupérer toutes les `Recolte` liées à ces IDs.
        *   Calculer la somme des `quantiteOliveKg`.
        *   Fusionner les listes de `WorkerAttendance` (en évitant les doublons si un ouvrier a fait plusieurs collectes dans la même tournée).
        *   Concaténer les `notesGlobales`.
*   **Mise à jour du Controller** :
    *   `POST /api/recoltes` : Doit valider que la Collecte existe avant de sauvegarder.
    *   `GET /api/recoltes/tournee/{tourId}` : Retournera désormais l'objet agrégé (somme).
    *   `GET /api/recoltes/collecte/{collecteId}` : Retournera le détail brut par verger.

### Phase 2 : Frontend (Angular)
*   **Service API** :
    *   Adapter `recolte.service.ts` pour pointer vers les nouveaux chemins d'API.
*   **Composant Formulaire (Harvest Form)** :
    *   Modifier le composant pour qu'il s'ouvre depuis une ligne de "Collecte" et non plus seulement à la fin de la "Tournée".
*   **Dashboard & Reporting** :
    *   Mettre à jour la vue "Détails de la Tournée" pour afficher le résumé calculé (le "Total Récolté" de la tournée).

### Phase 3 : Données & Tests
*   **Migration** : Script de nettoyage ou de mise à jour des données existantes pour lier les récoltes aux collectes correspondantes.
*   **Validation** : Vérifier que le rapport PDF généré affiche bien soit le détail par verger, soit le total de la tournée selon le besoin.

---

## 🎯 3. Flexibilité de Consultation
L'objectif est d'offrir une double visibilité :
1.  **Vue par Collecte** : Détails granulaire pour chaque verger (Quantité, présence, état du matériel spécifique).
2.  **Vue par Tournée** : Vision consolidée (Agrégation par somme) pour le responsable logistique afin de connaître la performance globale de la journée.

---

## 🧪 4. Critères d'Acceptation
1. [ ] Je peux enregistrer une récolte différente pour chaque verger d'une même tournée.
2. [ ] Si j'interroge le résumé de la tournée, la somme des kilos correspond exactement à l'addition des récoltes individuelles.
3. [ ] L'agent conversationnel IA peut toujours répondre à "Quel est le total de la tournée X ?" en utilisant le nouvel endpoint d'agrégation.
