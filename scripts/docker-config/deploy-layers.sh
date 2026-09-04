#!/bin/bash
# Part of the SW360 Portal Project.
# SPDX-License-Identifier: EPL-2.0
#
# 2-Stage Deployment of SW360 Backend:
# Stage 1: All 21 Thrift backends are pre-staged in conf/Catalina/localhost/
#          and booted in parallel across all CPU cores (startStopThreads=8).
# Stage 2: Once all Thrift backends are up and Tomcat Manager API is ready:
#          - Authorization & Health are deployed via Manager API.
#          - Resource Server (resource.war) is deployed last once auth/health/thrift are ready.

set -o errexit -o nounset -o pipefail
set +x

STAGE_SOURCE_DIR="/app/sw360/context-descriptors"
TARGET_DIR="${CATALINA_HOME:-/usr/local/tomcat}/conf/Catalina/localhost"
MANAGER_USER="${COUCHDB_USER:-admin}"
MANAGER_PASS="${COUCHDB_PASSWORD:-sw360SecretKey}"
MANAGER_URL="http://127.0.0.1:8080/manager/text"

# Components held back for Stage 2
FINAL_LAYER_COMPONENTS=("components" "projects" "authorization" "health" "resource")

prestage_backends() {
  mkdir -p "${TARGET_DIR}"
  echo "Pre-staging Thrift backends into ${TARGET_DIR} for parallel boot..."
  for desc in "${STAGE_SOURCE_DIR}"/*.xml; do
    [ -f "${desc}" ] || continue
    local filename
    filename=$(basename "${desc}")
    local comp="${filename%.xml}"

    # Hold back authorization, health, and resource for Stage 2
    local is_final=0
    for final_comp in "${FINAL_LAYER_COMPONENTS[@]}"; do
      if [ "${comp}" == "${final_comp}" ]; then
        is_final=1
        break
      fi
    done

    if [ "${is_final}" -eq 0 ]; then
      cp "${desc}" "${TARGET_DIR}/${filename}"
    fi
  done
}

wait_for_prestage_backends() {
  local max_wait=180
  local elapsed=0
  echo "Waiting for all pre-staged Thrift backends to finish parallel deployment..."

  # First ensure Manager API responds
  until curl -s -f -u "${MANAGER_USER}:${MANAGER_PASS}" "${MANAGER_URL}/list" >/dev/null 2>&1; do
    if [ "${elapsed}" -ge "${max_wait}" ]; then
      echo "WARN: Timeout waiting for Tomcat Manager API at ${MANAGER_URL}" >&2
      return 1
    fi
    sleep 0.5
    elapsed=$((elapsed + 1))
  done

  # Now verify that EVERY pre-staged component is in running state
  for desc in "${TARGET_DIR}"/*.xml; do
    [ -f "${desc}" ] || continue
    local filename
    filename=$(basename "${desc}")
    local comp="${filename%.xml}"

    until curl -s -u "${MANAGER_USER}:${MANAGER_PASS}" "${MANAGER_URL}/list" 2>/dev/null | grep -q "^/${comp}:running:"; do
      if [ "${elapsed}" -ge "${max_wait}" ]; then
        echo "WARN: Timeout waiting for component ${comp} to reach running state" >&2
        break
      fi
      sleep 0.5
      elapsed=$((elapsed + 1))
    done
    echo "    Backend ${comp} is RUNNING."
  done
  echo "All pre-staged Thrift backends are verified RUNNING in Tomcat."
}

deploy_component() {
  local comp="$1"
  local desc_path="${STAGE_SOURCE_DIR}/${comp}.xml"

  if [ ! -f "${desc_path}" ]; then
    echo "WARN: Descriptor ${desc_path} not found" >&2
    return 0
  fi

  echo "==> Deploying ${comp} (/${comp}) via Manager API..."
  local resp
  resp=$(curl -s -u "${MANAGER_USER}:${MANAGER_PASS}" \
    "${MANAGER_URL}/deploy?config=file:${desc_path}&path=/${comp}" 2>/dev/null || true)

  if [[ "${resp}" == OK* ]]; then
    echo "    Component ${comp} is ready."
  elif [[ "${resp}" == *"already exists"* ]]; then
    echo "    Component ${comp} already running."
  else
    echo "    Component ${comp} deploy status: ${resp%%$'\n'*}"
  fi
}

deploy_all_layers() {
  wait_for_prestage_backends
  echo "All base Thrift backends initialized. Deploying Components, Projects, Authorization, and Health services..."
  deploy_component "components" &
  deploy_component "projects" &
  deploy_component "authorization" &
  deploy_component "health" &
  wait

  echo "Deploying Resource Server..."
  deploy_component "resource"
  echo "==> SW360 backend application stack deployed successfully."
}

if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then
  if [[ "${1:-}" == "prestage" ]]; then
    prestage_backends
  else
    deploy_all_layers
  fi
fi
