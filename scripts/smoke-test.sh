#!/usr/bin/env bash
set -euo pipefail

base=${1:-http://localhost:8088}
api=${base%/}/api

post() {
  curl -fsS --max-time 15 -H 'Content-Type: application/json' --data "$2" "$api/$1"
}

wait_for() {
  local path=$1 filter=$2 result
  for ((attempt = 0; attempt < 15; attempt++)); do
    if result=$(curl -fsS --max-time 3 "$api/$path" 2>/dev/null) && jq -e "$filter" <<< "$result" >/dev/null; then
      return 0
    fi
    sleep 1
  done
  printf 'Projection indisponible : %s\n' "$path" >&2
  return 1
}

beneficiary=$(post beneficiaries \
  '{"firstName":"Sara","lastName":"Smoke Test","rib":"000000000000000000000001","personType":"PHYSIQUE"}' \
  | jq -er '.id')
wait_for "beneficiaries/$beneficiary" '.firstName == "Sara"'
printf 'Bénéficiaire créé et projeté : %s\n' "$beneficiary"

payload=$(jq -nc --arg id "$beneficiary" \
  '{beneficiaryId:$id,sourceRib:"000000000000000000000010",amount:105,description:"Smoke Test",type:"NORMAL"}')
transfer=$(post transfers "$payload" | jq -er '.id')
wait_for "transfers/$transfer" '.status == "PENDING"'
printf 'Virement PENDING : %s\n' "$transfer"

post "transfers/$transfer/status" '{"status":"EXECUTED"}' >/dev/null
wait_for "transfers/$transfer" '.status == "EXECUTED"'
printf 'Virement EXECUTED : %s\n' "$transfer"

question=$(jq -nc --arg id "$transfer" '{message:("Quel est le statut du virement " + $id + " ?")}')
post chat "$question" | jq -er 'select(.mode == "mcp-demo" and (.answer | contains("EXECUTED"))) | .answer'
