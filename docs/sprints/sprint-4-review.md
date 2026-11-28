# Sprint 4 Review — `v0.5.0` (Vie Interne : Documents Communs, Kits, CSE & RSE)

## Périmètre livré (13 pts — 128/146 pts cumulés, 99/108 endpoints cumulés, 6/6 schémas MariaDB actifs)

### US-028 (5 pts) — Documents Communs & Kits d'Accueil (7 endpoints)
- Schéma isolé **`sirh_internal_life`** (`V1__init_internal_life_schema.sql` : tables `common_documents`, `staff_representatives`, `rse_ideas`).
- Endpoints `/api/v1/common-documents` : liste multi-filtres (`companyId`, `category`, `isWelcomeKit`, `contractTypeId`, `archived`, `search`), détail, téléchargement (`StorageScope.COMMON_PUBLIC`), upload multipart + Magic Bytes, mise à jour avec `rowVersion` (`409`), archivage/désarchivage (`PATCH /{id}/archive`) et suppression.
- **Filtrage kit d'accueil** : tout filtre `contractTypeId` inclut automatiquement les documents globaux (`contractTypeId = null`) et les documents spécifiques au type de contrat demandé.
- **Cloisonnement CSE strict** : `common-docs:write:cse` n'autorise l'écriture/archivage/suppression que sur `CSE_PV`, `CSE_BDE` et `HARASSMENT_BEST_PRACTICES` (`403` sur toutes les autres catégories).

### US-029 (3 pts) — Annuaire Représentants du Personnel CSE (5 endpoints)
- Endpoints `/api/v1/staff-representatives` : liste filtrable (`companyId`, `role`, `harassmentAdvisor`, `search`), détail, création, mise à jour (`rowVersion`), suppression.
- Contrôles métier : validation entreprise & salarié optionnel via ports inter-modules, cohérence dates de mandat, unicité `(companyId, email)` (`409`), écriture restreinte à `staff-reps:write` (HR/Admin/CSE).

### US-030 (5 pts) — Boîte à Idées RSE (7 endpoints)
- Endpoints `/api/v1/rse-ideas` : liste paginée (`locationId`, `status`, `mineOnly`), détail, téléchargement pièce jointe chiffrée AES-256-GCM (`StorageScope.EMPLOYEE_SENSITIVE`), soumission multipart, édition auteur, traitement RH (`PATCH /{id}/status`) et suppression.
- **Workflow & ABAC stricts** : l'auteur ne peut modifier (`409`) ni supprimer (`403`) son idée dès qu'elle quitte le statut `SUBMITTED` ; seul `rse:treat` (RH+) peut lister toutes les idées, changer le statut (`IN_REVIEW`, `TREATED`, `REJECTED`) avec commentaire RH ou supprimer une idée traitée.

## Intégrité référentielle & Tests
- `InternalLifeReferenceChecker` protège `ContractType` et `Location` contre la suppression en cas de référence active (`409 Conflict`).
- Tests unitaires (`InternalLifeServicesTest`) et tests d'intégration Testcontainers (`InternalLifeIT`) couvrant les 19 routes et les règles CSE / Welcome Kit / RSE.
