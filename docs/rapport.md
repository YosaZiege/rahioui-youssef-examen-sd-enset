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

### Architecture technique

```mermaid
flowchart LR
    UI["Interface React<br/>À intégrer"]:::pending
    CHAT["Chat Bot Service<br/>À valider de bout en bout"]:::pending
    GW["Spring Cloud Gateway<br/>8080"]:::technical
    CFG["Config Server<br/>8888"]:::technical
    EU["Eureka Server<br/>8761"]:::technical
    AX["Axon Server<br/>Stockage et diffusion des événements"]:::event

    subgraph WRITE["Écriture : Command Side"]
        BC["CreateBeneficiary"]:::write --> BA["BeneficiaryAggregate<br/>Validation du RIB"]:::write
        TC["CreateTransfer<br/>ChangeTransferStatus"]:::write --> TA["TransferAggregate<br/>Montant, solde et état"]:::write
    end

    subgraph READ["Lecture : Query Side"]
        BP["BeneficiaryProjection"]:::read --> BH[("H2 bénéficiaires<br/>BeneficiaryView")]:::read
        TP["TransferProjection"]:::read --> TH[("H2 virements<br/>TransferView")]:::read
        BQ["BeneficiaryQueryController"]:::read --> BH
        TQ["TransferQueryController"]:::read --> TH
    end

    subgraph MCP["Outils MCP testés"]
        BM["getBeneficiary"]:::mcp
        TM["getTransferStatus"]:::mcp
    end

    UI -. REST .-> GW
    GW -. Conversation .-> CHAT
    CHAT -. MCP HTTP/SSE .-> BM
    CHAT -. MCP HTTP/SSE .-> TM
    GW -->|Charge les routes| CFG
    GW -->|Résout les services| EU
    GW -->|POST bénéficiaires| BC
    GW -->|POST virements et statut| TC
    GW -->|GET bénéficiaires| BQ
    GW -->|GET virements| TQ
    BA -->|BeneficiaryCreated| AX
    TA -->|TransferCreated et TransferStatusChanged| AX
    AX -->|Flux asynchrone| BP
    AX -->|Flux asynchrone| TP
    BM -->|Lecture seule| BH
    TM -->|Lecture seule| TH

    classDef write fill:#fff1dc,stroke:#c27820,color:#78350f
    classDef read fill:#e0efff,stroke:#3978bd,color:#1e3a5f
    classDef event fill:#f0e6ff,stroke:#8055bb,color:#4c1d95
    classDef mcp fill:#e2f5e9,stroke:#438b62,color:#14532d
    classDef technical fill:#f1f5f9,stroke:#64748b,color:#1e293b
    classDef pending fill:#f8fafc,stroke:#64748b,color:#334155,stroke-dasharray:5 5
```

*Figure 1. Architecture technique du POC bancaire distribué : CQRS, Event Sourcing et MCP.*

L’orange désigne l’écriture, le bleu la lecture, le violet le stockage et la diffusion des événements, le vert les outils MCP testés et le gris les services techniques. Les pointillés signalent le parcours cible avec React et le chatbot. Les tests décrits en Q5 portent sur les outils MCP ; la conversation de bout en bout reste à valider.

Le POC comporte deux microservices métier : `beneficiary-service` et `transfer-service`. Spring Cloud Gateway charge ses routes auprès de Config Server et utilise Eureka pour résoudre les destinations `lb://beneficiary-service` et `lb://transfer-service`.

Les requêtes POST transmettent des commandes aux agrégats. Ceux-ci vérifient les règles métier avant d’émettre des événements. Axon Server conserve ces événements et les projections les traitent de manière asynchrone pour alimenter la base H2 de chaque service. Les contrôleurs GET et les outils `getBeneficiary` et `getTransferStatus` consultent les modèles de lecture via les repositories de leur service. La passerelle et le chatbot n’accèdent pas directement aux bases.

### Diagramme de classes global

```mermaid
classDiagram
    direction LR
    namespace Beneficiaires {
        class BeneficiaryAggregate {
            <<Aggregate>>
            -UUID id
            -String lastName
            -String firstName
            -String rib
            -PersonType personType
            -isRibValid(String rib) boolean
        }
        class CreateBeneficiary {
            <<Command>>
            UUID id
            String lastName
            String firstName
            String rib
            PersonType personType
        }
        class BeneficiaryCreated {
            <<Event>>
            UUID id
            String lastName
            String firstName
            String rib
            PersonType personType
        }
        class BeneficiaryProjection {
            <<EventHandler>>
            ~on(BeneficiaryCreated event) void
        }
        class BeneficiaryView {
            <<Entity>>
            -UUID id
            -String lastName
            -String firstName
            -String rib
            -PersonType personType
        }
        class PersonType {
            <<enumeration>>
            PHYSIQUE
            MORALE
        }
    }

    namespace Virements {
        class TransferAggregate {
            <<Aggregate>>
            -UUID id
            -UUID beneficiaryId
            -String sourceRib
            -BigDecimal amount
            -String description
            -Instant createdAt
            -TransferType type
            -TransferStatus status
            -hasSufficientBalance(String rib, BigDecimal amountToDebit) boolean
            ~handle(ChangeTransferStatus cmd) void
        }
        class CreateTransfer {
            <<Command>>
            UUID id
            UUID beneficiaryId
            String sourceRib
            BigDecimal amount
            String description
            Instant createdAt
            TransferType type
        }
        class ChangeTransferStatus {
            <<Command>>
            UUID id
            TransferStatus status
        }
        class TransferCreated {
            <<Event>>
            UUID id
            UUID beneficiaryId
            String sourceRib
            BigDecimal amount
            String description
            Instant createdAt
            TransferType type
            TransferStatus status
        }
        class TransferStatusChanged {
            <<Event>>
            UUID id
            TransferStatus status
        }
        class TransferProjection {
            <<EventHandler>>
            ~on(TransferCreated event) void
            ~on(TransferStatusChanged event) void
        }
        class TransferView {
            <<Entity>>
            -UUID id
            -UUID beneficiaryId
            -String sourceRib
            -BigDecimal amount
            -String description
            -Instant createdAt
            -TransferType type
            -TransferStatus status
            ~setStatus(TransferStatus status) void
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
            ~canMoveTo(TransferStatus target) boolean
        }
    }

    CreateBeneficiary ..> BeneficiaryAggregate : commande
    BeneficiaryAggregate ..> BeneficiaryCreated : émet
    BeneficiaryCreated ..> BeneficiaryProjection : traité par
    BeneficiaryProjection --> BeneficiaryView : alimente
    BeneficiaryAggregate ..> PersonType : utilise

    CreateTransfer ..> TransferAggregate : commande
    ChangeTransferStatus ..> TransferAggregate : commande
    TransferAggregate ..> TransferCreated : émet
    TransferAggregate ..> TransferStatusChanged : émet
    TransferCreated ..> TransferProjection : traité par
    TransferStatusChanged ..> TransferProjection : traité par
    TransferProjection --> TransferView : alimente
    TransferAggregate ..> TransferType : utilise
    TransferAggregate ..> TransferStatus : utilise
    TransferAggregate "0..*" --> "1" BeneficiaryAggregate : référence logique beneficiaryId
```

*Figure 2. Diagramme de classes des domaines bénéficiaires et virements.*

| Stéréotype | Rôle |
|---|---|
| `Aggregate` | Valide les règles métier et maintient l’état à partir des événements. |
| `Command` | Porte une demande de modification. |
| `Event` | Décrit un changement métier accepté. |
| `EventHandler` | Traite les événements pour alimenter le modèle de lecture. |
| `Entity` | Modèle de lecture persisté dans H2. |
| `enumeration` | Définit les valeurs autorisées pour un type métier. |

Chaque domaine possède son propre agrégat, ses commandes, ses événements et son modèle de lecture. Le diagramme omet les getters, les constructeurs techniques et les repositories. Un bénéficiaire peut être référencé par zéro ou plusieurs virements. Chaque virement porte un `beneficiaryId` de type `UUID`. Cet identifiant relie les deux domaines sans clé étrangère entre leurs bases. Le service des virements ne vérifie pas l’existence du bénéficiaire dans cette version du POC.

### Cohérence éventuelle

Un POST qui renvoie `202 Accepted` ne garantit pas que le modèle de lecture soit déjà à jour. Avant que la projection ait traité l’événement, un GET peut encore renvoyer l’ancienne valeur ou, après une création, un `404`. Le test de la Q3 illustre ce délai : le premier GET a renvoyé `404`, puis le bénéficiaire est devenu accessible avec un `200 OK`.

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

Le chatbot utilise les deux serveurs MCP et expose `POST /api/chat` via Gateway. En mode `mcp-demo`, un traitement local repère le type de question et l’UUID, puis invoque l’outil correspondant. En mode `openai`, le modèle sélectionne un outil parmi les deux autorisés. La clé est fournie par variable d’environnement.

La question « Quel est le statut du virement … ? » envoyée via Gateway a retourné `HTTP 200` et `État du virement : EXECUTED.` en mode `mcp-demo`.

_Insérer les captures des appels MCP et de la réponse du chatbot._

## Q6 — Services techniques

Config Server (`8888`) sert les routes depuis `config-repository/gateway-service.yml`. Au démarrage, la passerelle réactive (`8080`) récupère cette configuration et consulte Eureka (`8761`) pour résoudre les destinations `lb://beneficiary-service` et `lb://transfer-service`. Les adresses des services métier ne sont pas inscrites dans les routes.

Le registre Eureka affiche les deux services à l’état `UP`. Les deux GET envoyés au port `8080` retournent `200`, avec notamment un virement `EXECUTED` dans la liste. Un POST de bénéficiaire envoyé via la passerelle avec un RIB invalide retourne le `400` du service métier.

_Insérer la capture du registre Eureka, de la configuration servie et des réponses via le port `8080`._

## Q7 — Interface web

L’interface React réunit les bénéficiaires, les virements et l’assistant sur une seule page. Les appels `/api` passent par la passerelle ; en local, Vite les redirige vers le port `8080`. Après une création ou un changement d’état, l’interface attend brièvement la mise à jour de la projection avant de rafraîchir la liste.

Test dans Chromium : création d’un bénéficiaire, création d’un virement de `105 DH`, affichage de `PENDING`, exécution du virement, puis confirmation de l’état `EXECUTED` par l’assistant.

_Insérer une capture de la page avec le virement exécuté et la réponse de l’assistant._

## Q8 — DevOps

Maven compile et teste les services Java ; Vite compile l’interface React. Les Dockerfiles emballent les JAR et le dossier `dist`. Docker Compose démarre Axon Server, les six services Spring et Nginx. La configuration attend qu’Axon et les services nécessaires répondent avant de démarrer les composants qui en dépendent. En mode conteneur, Nginx relaie `/api/` vers Gateway. Les données Axon et les projections H2 sont conservées dans des volumes distincts.

Une instance Compose démarrée avec des volumes neufs a été vérifiée dans Chromium sur le port `8088` : création d’un bénéficiaire, passage du virement de `PENDING` à `EXECUTED` et lecture de cet état par le chatbot MCP.

_Insérer la capture de `docker compose ps`. Compléter avec le résultat du pipeline GitHub Actions._

## Q9 — Proposition de sécurité

_À compléter : authentification, contrôle d’accès par propriétaire et par rôle, protection des communications interservices._

## Conclusion

_À compléter : fonctionnalités vérifiées, limites du POC et améliorations possibles._
