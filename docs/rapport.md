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

_À compléter : règles de montant et de solde, transitions autorisées, captures des tests nominaux et des rejets._

## Q5 — Assistant conversationnel MCP

_À compléter : outils disponibles, lecture des projections, traces de découverte et d’invocation, résultat d’une conversation._

## Q6 — Services techniques

_À compléter : captures des routes Gateway, de la découverte Eureka et de la configuration effectivement chargée._

## Q7 — Interface web

_À compléter : parcours de test et captures de l’interface connectée à la passerelle._

## Q8 — DevOps

_À compléter : Dockerfiles, exécution Compose, étapes d’intégration et de déploiement, résultats du pipeline._

## Q9 — Proposition de sécurité

_À compléter : authentification, contrôle d’accès par propriétaire et par rôle, protection des communications interservices._

## Conclusion

_À compléter : fonctionnalités vérifiées, limites du POC et améliorations possibles._
