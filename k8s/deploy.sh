#!/usr/bin/env bash
# Despliega Sylvie en el namespace indicado.
#
#   NAMESPACE=sylvie POSTGRES_PASSWORD='...' ./k8s/deploy.sh
#
# Variables: NAMESPACE (obligatoria), POSTGRES_PASSWORD (obligatoria),
#            POSTGRES_USER (sylvie_user), POSTGRES_DB (sylvie_db), IMAGE_REGISTRY (fhendedrox)
set -euo pipefail
cd "$(dirname "$0")/.."

: "${NAMESPACE:?Definir NAMESPACE}"
: "${POSTGRES_PASSWORD:?Definir POSTGRES_PASSWORD}"
POSTGRES_USER="${POSTGRES_USER:-sylvie_user}"
POSTGRES_DB="${POSTGRES_DB:-sylvie_db}"
IMAGE_REGISTRY="${IMAGE_REGISTRY:-fhendedrox}"

kubectl get namespace "$NAMESPACE" >/dev/null 2>&1 || kubectl create namespace "$NAMESPACE"

# Secret y ConfigMap se generan (idempotente) en vez de versionarlos:
# así no hay contraseñas en git y init.sql tiene una sola copia (docker/init.sql).
kubectl -n "$NAMESPACE" create secret generic sylvie-db \
  --from-literal=POSTGRES_USER="$POSTGRES_USER" \
  --from-literal=POSTGRES_PASSWORD="$POSTGRES_PASSWORD" \
  --from-literal=POSTGRES_DB="$POSTGRES_DB" \
  --dry-run=client -o yaml | kubectl apply -f -
kubectl -n "$NAMESPACE" create configmap postgres-init \
  --from-file=init.sql=docker/init.sql \
  --dry-run=client -o yaml | kubectl apply -f -

kubectl -n "$NAMESPACE" apply -f k8s/01-postgres.yaml
sed "s|IMAGE_REGISTRY|$IMAGE_REGISTRY|g" k8s/02-microservicios.yaml | kubectl -n "$NAMESPACE" apply -f -

echo "Listo. Gateway expuesto en http://<IP-del-nodo>:30001"
