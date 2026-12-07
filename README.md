# Tests

## Compilation et Axon

```bash
mvn -B -ntp verify
docker compose config -q
docker compose up -d axonserver
curl -fsS --retry 15 --retry-all-errors --retry-delay 1 http://localhost:8024/actuator/health
```

## Config et Eureka — un terminal par service

```bash
java -jar config-service/target/config-service-0.0.1-SNAPSHOT.jar
```

```bash
java -jar discovery-service/target/discovery-service-0.0.1-SNAPSHOT.jar
```

## Terminal 1 — Bénéficiaires

```bash
java -jar beneficiary-service/target/beneficiary-service-0.0.1-SNAPSHOT.jar
```

## Terminal 2 — Virements

```bash
java -jar transfer-service/target/transfer-service-0.0.1-SNAPSHOT.jar
```

## Terminal 3 — Tests HTTP (Q3–Q4, avec `jq`)

```bash
beneficiaries=http://localhost:8081/api/beneficiaries
transfers=http://localhost:8082/api/transfers

beneficiary=$(curl -fsS -w '\nHTTP %{http_code}\n' "$beneficiaries" -H 'Content-Type: application/json' \
  -d '{"lastName":"Test","firstName":"Sara","rib":"000000000000000000000001","personType":"PHYSIQUE"}' \
  | tee /dev/stderr | jq -Rr 'fromjson? | .id')  # 202
curl -i -f --retry 5 --retry-all-errors --retry-delay 1 "$beneficiaries/$beneficiary"  # 200
curl -i "$beneficiaries" -H 'Content-Type: application/json' \
  -d '{"lastName":"Test","firstName":"Rejected","rib":"12345","personType":"PHYSIQUE"}'  # 400

create_transfer() {
  curl -sS -w '\nHTTP %{http_code}\n' "$transfers" -H 'Content-Type: application/json' \
    -d "{\"beneficiaryId\":\"$beneficiary\",\"sourceRib\":\"$1\",\"amount\":$2,\"description\":\"Essai Q4\",\"type\":\"NORMAL\"}"
}

id=$(create_transfer 000000000000000000000010 100.01 \
  | tee /dev/stderr | jq -Rr 'fromjson? | .id')  # 202
curl -i -f --retry 5 --retry-all-errors --retry-delay 1 "$transfers/$id"  # 200 PENDING
curl -i "$transfers/$id/status" -H 'Content-Type: application/json' -d '{"status":"EXECUTED"}'  # 202
sleep 1
curl -i "$transfers/$id"  # 200 EXECUTED
curl -i "$transfers/$id/status" -H 'Content-Type: application/json' -d '{"status":"CANCELED"}'  # 409
create_transfer 000000000000000000000010 100     # 400 : minimum strict
create_transfer 000000000000000000000011 100.01  # 422 : solde insuffisant
```

## Gateway — terminal dédié

```bash
java -jar gateway-service/target/gateway-service-0.0.1-SNAPSHOT.jar
```

## Tests HTTP (Q6)

```bash
curl -fsS http://localhost:8888/gateway-service/default | jq
curl -fsS -H 'Accept: application/json' http://localhost:8761/eureka/apps \
  | jq '.applications.application[] | {name, status: .instance[0].status}'
curl -i http://localhost:8080/api/beneficiaries
curl -i http://localhost:8080/api/transfers
curl -i http://localhost:8080/api/beneficiaries -H 'Content-Type: application/json' \
  -d '{"lastName":"Test","firstName":"Gateway","rib":"12345","personType":"PHYSIQUE"}'
```

## Tests MCP (Q5)

```bash
beneficiary=$(curl -fsS http://localhost:8081/api/beneficiaries | jq -er '.[0].id')
transfer=$(curl -fsS http://localhost:8082/api/transfers | jq -er 'first(.[] | select(.status == "EXECUTED")) | .id')
python3 scripts/check-mcp.py http://localhost:8081 getBeneficiary "$beneficiary"
python3 scripts/check-mcp.py http://localhost:8082 getTransferStatus "$transfer"
```

## Chatbot (Q5) — terminal dédié

```bash
EUREKA_INSTANCE_IP_ADDRESS=127.0.0.1 java -jar chat-bot-service/target/chat-bot-service-0.0.1-SNAPSHOT.jar
```

```bash
transfer=$(curl -fsS http://localhost:8080/api/transfers | jq -er 'first(.[] | select(.status == "EXECUTED")) | .id')
jq -nc --arg id "$transfer" '{message: ("Quel est le statut du virement " + $id + " ?")}' \
  | curl -fsS http://localhost:8080/api/chat -H 'Content-Type: application/json' -d @- | jq
```

## Chatbot avec OpenAI — test local sur le port 8183

```bash
read -rs OPENAI_API_KEY  # Coller la nouvelle clé et appuyer sur Entrée (saisie masquée).
OPENAI_API_KEY="$OPENAI_API_KEY" AI_CHAT_MODEL=openai EUREKA_ENABLED=false \
  java -jar chat-bot-service/target/chat-bot-service-0.0.1-SNAPSHOT.jar --server.port=8183
unset OPENAI_API_KEY
```

```bash
transfer=$(curl -fsS http://localhost:8080/api/transfers | jq -er 'first(.[] | select(.status == "EXECUTED")) | .id')
jq -nc --arg id "$transfer" '{message: ("Quel est le statut du virement " + $id + " ?")}' \
  | curl -fsS http://localhost:8183/api/chat -H 'Content-Type: application/json' -d @- | jq
```

## Interface React (Q7) — terminal dédié

```bash
npm --prefix frontend ci
npm --prefix frontend run dev
```

```bash
curl -fsS http://localhost:5173/api/beneficiaries | jq
npm --prefix frontend run build
```

## Docker Compose (Q8)

```bash
mvn -B -ntp verify
npm --prefix frontend ci
npm --prefix frontend run build
docker compose up -d --build --wait --wait-timeout 140
docker compose ps
curl -fsS http://localhost:8088/api/beneficiaries | jq
```

## Test de bout en bout (Docker Compose, mode `mcp-demo`)

```bash
# Crée un bénéficiaire et un virement fictifs à chaque exécution.
bash scripts/smoke-test.sh http://localhost:8088
```
