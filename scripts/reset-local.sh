#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

ASSUME_YES=false
RESTART=true

usage() {
  cat <<'USAGE'
Usage: scripts/reset-local.sh [--yes] [--down-only]

Stops the local PaymentLab infrastructure and deletes its Docker volumes
(all PostgreSQL data and all Kafka topics), then starts it again empty.

  --yes        skip the interactive confirmation
  --down-only  do not start the infrastructure again after the reset
USAGE
}

for argument in "$@"; do
  case "${argument}" in
    --yes) ASSUME_YES=true ;;
    --down-only) RESTART=false ;;
    -h|--help) usage; exit 0 ;;
    *) echo "Unknown option: ${argument}" >&2; usage >&2; exit 2 ;;
  esac
done

echo "This will permanently delete the local PaymentLab data:"
echo "  - PostgreSQL volume (merchants, payments, refunds, ledger, notifications)"
echo "  - Kafka volume (all topics and consumer offsets)"

if [[ "${ASSUME_YES}" != true ]]; then
  read -r -p "Type 'reset' to continue: " answer
  if [[ "${answer}" != "reset" ]]; then
    echo "Aborted, nothing was changed."
    exit 1
  fi
fi

docker compose down --volumes --remove-orphans

if [[ "${RESTART}" == true ]]; then
  docker compose up -d --wait
  echo "Local infrastructure is running with empty volumes."
  echo "Start the application with ./gradlew bootRun to apply migrations and seed data."
else
  echo "Local infrastructure and volumes were removed."
fi
