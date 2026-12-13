/**
 * Seed – comptes de TEST (un par rôle) — développement uniquement.
 * ================================================================
 * Mot de passe de tous ces comptes : Test@1234   (hash BCrypt ci-dessous)
 *
 * Lancer depuis le dossier OliveRAR-Backend :
 *   mongosh olive_db src/main/resources/seed_users.js
 *
 * Idempotent : un compte dont l'e-mail existe déjà N'EST PAS modifié.
 * Ne jamais utiliser ces comptes ni ce mot de passe en production.
 */

const hash = "$2a$10$wO5aCcKgKaWcWIDZQjilteN4Xi0OEvgYNGUw2MsEGhaKfyKNrXr7.";

const comptes = [
  { nom: "Cooperative", prenom: "Responsable", email: "ag1@cooperative.tn", phoneNumber: "20000001", role: "RESPONSABLE_COOPERATIVE" },
  { nom: "Agriculteur", prenom: "Test",        email: "ag2@cooperative.tn", phoneNumber: "20000002", role: "AGRICULTEUR" },
  { nom: "Logistique",  prenom: "Responsable", email: "ag3@cooperative.tn", phoneNumber: "20000003", role: "RESPONSABLE_LOGISTIQUE" },
  { nom: "Recolte",     prenom: "Chef",        email: "ag4@cooperative.tn", phoneNumber: "20000004", role: "RESPONSABLE_CHEF_RECOLTE" },
  { nom: "Ouvrier",     prenom: "Test",        email: "ouv1@cooperative.tn", phoneNumber: "20000005", role: "OUVRIER", disponibilite: "DISPONIBLE" }
];

comptes.forEach(c => {
  if (db.users.findOne({ email: c.email })) {
    print("= existe déjà, inchangé : " + c.email);
    return;
  }
  db.users.insertOne({
    ...c,
    password: hash,
    _class: c.role === "OUVRIER" ? "ouvrier" : "com.cooperative.olive.entity.User"
  });
  print("+ créé : " + c.email + " (" + c.role + ")");
});
