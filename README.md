# Tests

## Compilation et Axon

```bash
mvn -B -ntp verify
docker compose config -q
docker compose up -d axonserver
curl -fsS --retry 15 --retry-all-errors --retry-delay 1 http://localhost:8024/actuator/health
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
