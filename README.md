# POC bancaire — Examen Systèmes Distribués Agentiques

Projet Maven multi-module : gestion des bénéficiaires et des virements avec CQRS et Event Sourcing, et assistant conversationnel connecté aux modèles de lecture via MCP.

## Vérifier le socle

Prérequis : Java 17 ou plus récent, Maven et Docker Compose.

```bash
mvn -B -ntp verify
docker compose config -q
docker compose up -d axonserver
curl -fsS http://localhost:8024/actuator/health
```

Interface Axon Server : <http://localhost:8024>. Les applications locales utilisent le port gRPC `8124`. Les deux ports sont exposés uniquement sur la boucle locale.

## Modules et ports prévus

| Module | Rôle | Port HTTP prévu |
|---|---|---|
| `beneficiary-service` | Commandes, projection H2 et lecture MCP des bénéficiaires | `8081` |
| `transfer-service` | Commandes, projection H2 et lecture MCP des virements | `8082` |
| `chat-bot-service` | Assistant conversationnel et client MCP | `8083` |
| `discovery-service` | Registre Eureka | `8761` |
| `gateway-service` | Passerelle HTTP réactive | `8080` |
| `config-service` | Configuration centralisée | `8888` |

Voir le [rapport](docs/rapport.md) pour les diagrammes et le suivi des tests.
