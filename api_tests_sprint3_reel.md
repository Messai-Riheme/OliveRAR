# 📝 Tests API - Sprint 3 (Données Réelles)

Ce document contient les exemples de requêtes pour les modules du **Sprint 3**, basés sur la structure réelle de la base de données `olive_db` et les services implémentés.

---

## 🍇 1. Gestion des Récoltes

### Enregistrer une Récolte (`POST /api/recoltes`)
*Scénario : Le Chef de Récolte (Ahmed) clôture la tournée du jour pour le Verger de Sfax.*
```json
{
  "tourId": "65f123abc456def789000101",
  "vergerId": "65f123abc456def789000202",
  "chefId": "65f123abc456def789000001",
  "dateEnregistrement": "2026-05-10T17:45:00",
  "quantiteOliveKg": 2450.5,
  "attendance": [
    {
      "workerId": "65f123abc456def789000901",
      "workerName": "Yassine Jrad",
      "statut": "PRESENT",
      "heurePointage": "2026-05-10T07:30:00"
    },
    {
      "workerId": "65f123abc456def789000902",
      "workerName": "Sonia Mansour",
      "statut": "RETARD",
      "heurePointage": "2026-05-10T08:15:00"
    }
  ],
  "resourceChecks": [
    {
      "resourceUnitId": "CAM-001",
      "label": "Camion SCANIA 25T",
      "statutGlobal": "DISPONIBLE",
      "items": [
        { "label": "Niveau Huile", "checked": true },
        { "label": "Pneus", "checked": true },
        { "label": "Nettoyage Benne", "checked": true }
      ]
    },
    {
      "resourceUnitId": "TRC-001",
      "label": "Tracteur JOHN DEERE 6M",
      "statutGlobal": "DISPONIBLE",
      "items": [
        { "label": "Vérification Freins", "checked": true }
      ]
    }
  ],
  "notesGlobales": "Récolte abondante. Le matériel CAM-001 a parfaitement fonctionné."
}
```

---

## 📋 2. Suivi d’Activité

### Lister les activités de récolte (`GET /api/activites`)
*Exemple : Consulter les logs du module RÉCOLTE pour ce mois.*
`GET /api/activites?module=RECOLTE&debut=2026-05-01&page=0&size=15`

**Exemple de retour JSON :**
```json
{
  "content": [
    {
      "id": "66395b12abc001",
      "userId": "65f123abc456def789000001",
      "userNom": "Ahmed Ben Salem",
      "userRole": "RESPONSABLE_CHEF_RECOLTE",
      "type": "RECOLTE_ENREGISTREE",
      "module": "RECOLTE",
      "description": "Enregistrement de 2450.5kg d'olives pour le Verger de Sfax",
      "entiteId": "65f123abc456def789000101",
      "dateAction": "2026-05-10T17:45:00Z"
    }
  ],
  "totalElements": 1,
  "totalPages": 1
}
```

---

## 📊 3. KPI (Tableau de Bord Coopérative)

### Statistiques Globales (`GET /api/dashboard/cooperative?period=month`)

**Réponse réelle basée sur `DashboardService.java` :**
```json
{
  "global": {
    "totalVergers": 12,
    "totalAgriculteurs": 45,
    "totalHarvestedQuantity": 85400.0,
    "filtrable": {
      "quantity": 12450.5,
      "count": 5,
      "period": "month"
    }
  },
  "performance": {
    "readyVergers": 3,
    "totalReadyVergers": 12,
    "harvestProgress": 65.4,
    "totalEstimatedYield": 130500.0,
    "avgHarvestedPerCollecte": 2540.0,
    "harvestTrend": [
      { "period": "Mai", "quantity": 12450.5 },
      { "period": "Avril", "quantity": 15600.0 }
    ]
  },
  "activity": {
    "total": 156,
    "agriculteur": 120,
    "chefRecolte": 36,
    "period": "month"
  },
  "issues": {
    "FAIBLE": 8,
    "MOYENNE": 3,
    "CRITIQUE": 1
  }
}
```

---

## 💬 4. Agent Conversationnel

### Chat interactif (`POST /api/chat`)
*L'agent IA utilise les données réelles (via n8n) pour répondre.*

**Requête :**
```json
{
  "message": "Combien de kilos avons-nous récolté ce mois-ci et quel est l'état du camion CAM-002 ?"
}
```

**Réponse IA :**
```json
{
  "reply": "Pour le mois de Mai, nous avons récolté un total de 12 450,5 kg d'olives. Concernant le camion CAM-001, il est actuellement DISPONIBLE. En revanche, le CAM-002 est en MAINTENANCE (Révision annuelle) au garage de Sfax."
}
```

---

## 🛠️ 5. Outils de Diagnostic (IA n8n)

### Diagnostic Sanitaire (`GET /api/ai/issues`)
*Utilisé par l'IA pour lister les problèmes non résolus.*

**Réponse JSON :**
```json
{
  "total": 12,
  "critiques": 1,
  "cetteSemaine": 3,
  "resume": "12 problèmes signalés, dont 1 critique. 3 signalés cette semaine.",
  "issues": [
    {
      "id": "65f123abc456def789999001",
      "verger": "Verger El Zitoun Sud",
      "type": "MALADIE",
      "description": "Apparition de taches brunes sur les feuilles",
      "gravite": "CRITIQUE",
      "statut": "SIGNALE",
      "date": "06/05/2026 09:15",
      "signalePar": "Yassine Jrad"
    }
  ]
}
```
