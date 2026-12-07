# Examen Systèmes Distribués Agentiques

**ENSET Mohammedia — Université Hassan II de Casablanca**  
**Sujet :** POC bancaire distribué  
**Étudiant :** Youssef Rahioui  
**Enseignant :** Pr. Mohamed YOUSSFI

## Introduction et périmètre

Le projet vise à permettre la gestion de bénéficiaires et de virements par une interface web. Un assistant conversationnel consulte les informations des services métier via MCP. La preuve de concept utilise des données fictives ; aucun compte réel n’est débité.

## Q1 — Préparation

Le dépôt GitHub `YosaZiege/rahioui-youssef-examen-sd-enset` est initialement privé. Le parent Maven rassemble six modules Spring Boot. Le projet cible Java 17, avec Spring Boot 3.4.5, Spring Cloud 2024.0.2, Axon Framework 4.10.3 et Spring AI 1.0.0. Le build initial vérifie la compilation et l’empaquetage des six modules ; il ne contient pas encore de tests métier.

_Insérer les captures du build Maven et d’Axon Server._

## Q2 — Architecture technique et diagramme de classes

```mermaid
flowchart LR
    UI[Interface React] --> GW[Gateway réactif]
    GW --> B[Beneficiary Service]
    GW --> V[Transfer Service]
    GW --> CHAT[Chat Bot Service]
    CHAT -->|MCP : lecture bénéficiaires| B
    CHAT -->|MCP : lecture virements| V
    B -->|publication événements| AX[Axon Server / Event Store]
    V -->|publication événements| AX
    AX -->|flux d'événements| B
    AX -->|flux d'événements| V
    B --> BH[(H2 bénéficiaires)]
    V --> VH[(H2 virements)]
    B -. enregistrement .-> EU[Eureka]
    V -. enregistrement .-> EU
    CHAT -. enregistrement .-> EU
    GW -. découverte .-> EU
    CFG[Config Service] -. configuration .-> GW
```

Dans les deux services métier, la partie commande vérifie les règles sur un agrégat et publie un événement si elles sont respectées. Axon Server conserve les événements comme source de vérité. Les projecteurs traitent le flux et alimentent deux modèles de lecture H2 distincts. Une lecture peut donc ne pas refléter immédiatement une commande acceptée. Les outils MCP manipulent exclusivement les projections.

```mermaid
classDiagram
    class BeneficiaryAggregate {
        UUID id
        String lastName
        String firstName
        String rib
        PersonType personType
    }
    class TransferAggregate {
        UUID id
        UUID beneficiaryId
        String sourceRib
        BigDecimal amount
        String description
        Instant createdAt
        TransferType type
        TransferStatus status
    }
    class PersonType {
        <<enumeration>>
        PHYSIQUE
        MORALE
    }
    class TransferType {
        <<enumeration>>
        NORMAL
        INSTANTANE
    }
    class TransferStatus {
        <<enumeration>>
        PENDING
        EXECUTED
        REJECTED
        CANCELED
    }
    BeneficiaryAggregate --> PersonType
    TransferAggregate --> TransferType
    TransferAggregate --> TransferStatus
    BeneficiaryAggregate "1" <-- "0..*" TransferAggregate : beneficiaryId
    BeneficiaryAggregate ..> BeneficiaryCreated : émet
    TransferAggregate ..> TransferCreated : émet
    TransferAggregate ..> TransferStatusChanged : émet
    BeneficiaryProjection ..> BeneficiaryCreated : écoute
    BeneficiaryProjection --> BeneficiaryView : met à jour
    TransferProjection ..> TransferCreated : écoute
    TransferProjection ..> TransferStatusChanged : écoute
    TransferProjection --> TransferView : met à jour
```

La relation entre virement et bénéficiaire est une référence logique par identifiant, pas une clé étrangère entre bases. Les diagrammes représentent l’architecture cible du POC.

## Q3 — Gestion des bénéficiaires

`POST /api/beneficiaries` transmet la commande `CreateBeneficiary` à l’agrégat par le `CommandGateway`. La méthode privée `isRibValid` simule le service REST de contrôle du RIB : elle accepte exactement 24 chiffres et refuse une valeur composée uniquement de zéros. Cette vérification de test ne confirme ni l’existence du compte ni la validité d’une clé bancaire. En cas d’acceptation, l’agrégat émet `BeneficiaryCreated` et reconstruit son état à partir de cet événement. Le projecteur `beneficiary-projection` lit le flux Axon et enregistre `BeneficiaryView` dans H2. Les endpoints GET lisent uniquement ce modèle de lecture.

| Scénario | Résultat observé |
|---|---|
| Création avec le RIB fictif `000000000000000000000001` | HTTP `202 Accepted`, avec un identifiant et un en-tête `Location`. |
| Lecture du bénéficiaire par identifiant | Premier GET à `404` juste après le POST, puis `200 OK` avec le bénéficiaire : le délai de projection est visible. |
| Création avec le RIB `12345` | HTTP `400 Bad Request` ; l’entrée rejetée n’apparaît pas dans la liste. |
| Tests unitaires Axon | 3 réussis : événement attendu pour le RIB valide ; aucun événement pour le RIB court ou composé uniquement de zéros. |

_Insérer les captures des réponses HTTP 202, 200 et 400 et du résultat Maven._

## Q4 — Gestion des virements

`CreateTransfer` valide les données du virement dans l’agrégat. Le montant (`BigDecimal`) doit être strictement supérieur à `100 DH` et ne pas comporter de fraction de centime. Une méthode privée vérifie que le solde du compte source couvre le montant demandé. Elle retourne une réponse déterministe à partir de deux RIB fictifs : `1 000 DH` pour le compte se terminant par `10`, `100 DH` pour celui se terminant par `11` ; tout autre compte dispose d’un solde simulé nul. Le POC ne réserve et ne débite aucun solde. Le bénéficiaire est référencé par son identifiant, sans vérification d’existence dans ce module.

`TransferCreated` initialise le virement à `PENDING`. Le seul changement permis est `PENDING → EXECUTED`, `PENDING → REJECTED` ou `PENDING → CANCELED`. Les trois états d’arrivée sont terminaux. Lors d’une modification, Axon reconstruit l’état à partir des événements passés ; l’agrégat émet `TransferStatusChanged` seulement si la transition est valide. La projection `transfer-projection` applique ces deux événements au modèle de lecture H2, interrogé par les requêtes GET.

| Scénario | Résultat observé |
|---|---|
| `100,01 DH` avec un solde de `1 000 DH` | HTTP `202` ; le GET affiche `PENDING`. |
| Exactement `100 DH` | HTTP `400`. |
| `100,01 DH` avec un solde de `100 DH` | HTTP `422` : solde simulé insuffisant. |
| `PENDING → EXECUTED` | HTTP `202` ; le GET affiche `EXECUTED`. |
| `EXECUTED → CANCELED` | HTTP `409` ; le GET confirme que l’état reste `EXECUTED`. |
| Tests unitaires Axon | 13 réussis, dont le montant exactement égal au solde, les trois transitions permises et les rejets après reconstruction d’un état terminal. |

_Insérer les captures des lectures `PENDING` et `EXECUTED`, des rejets HTTP et du résultat Maven._

## Q5 — Assistant conversationnel MCP

Chaque service métier expose un serveur MCP Spring AI via HTTP/SSE sur son port interne. `getBeneficiary(id)` renvoie l’identité du bénéficiaire sans son RIB ; `getTransferStatus(id)` renvoie uniquement l’identifiant et l’état du virement. Les outils lisent les projections H2 et n’envoient aucune commande.

Le script `scripts/check-mcp.py` initialise une session MCP puis exécute `tools/list` et `tools/call`. Les appels ont retourné le bénéficiaire de test sans RIB et le statut `EXECUTED` du virement de test.

_Insérer la capture des appels MCP. Compléter avec le test conversationnel du chatbot._

## Q6 — Services techniques

Config Server (`8888`) sert les routes depuis `config-repository/gateway-service.yml`. Au démarrage, la passerelle réactive (`8080`) récupère cette configuration et consulte Eureka (`8761`) pour résoudre les destinations `lb://beneficiary-service` et `lb://transfer-service`. Les adresses des services métier ne sont pas inscrites dans les routes.

Le registre Eureka affiche les deux services à l’état `UP`. Les deux GET envoyés au port `8080` retournent `200`, avec notamment un virement `EXECUTED` dans la liste. Un POST de bénéficiaire envoyé via la passerelle avec un RIB invalide retourne le `400` du service métier.

_Insérer la capture du registre Eureka, de la configuration servie et des réponses via le port `8080`._

## Q7 — Interface web

_À compléter : parcours de test et captures de l’interface connectée à la passerelle._

## Q8 — DevOps

_À compléter : Dockerfiles, exécution Compose, étapes d’intégration et de déploiement, résultats du pipeline._

## Q9 — Proposition de sécurité

_À compléter : authentification, contrôle d’accès par propriétaire et par rôle, protection des communications interservices._

## Conclusion

_À compléter : fonctionnalités vérifiées, limites du POC et améliorations possibles._
