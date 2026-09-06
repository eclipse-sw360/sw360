#!/bin/env bash
# Part of the SW360 Portal Project.
# SPDX-License-Identifier: EPL-2.0

set -o errexit -o nounset -o pipefail

# Export sourced secrets so envsubst can see them when generating configs.
set -o allexport
if [ -f "/run/secrets/COUCHDB_SECRETS" ]; then
  source /run/secrets/COUCHDB_SECRETS
fi
if [ -f "/run/secrets/SW360_SECRETS" ]; then
  source /run/secrets/SW360_SECRETS
fi
set +o allexport

mkdir -p /etc/sw360/authorization /etc/sw360/rest

# Seed JWT signing keystore with explicit source precedence:
# 1) Docker secret JWT_KEYSTORE (operator override)
# 2) Existing persisted /etc/sw360/jwt-keystore.jks
# 3) Bundled fallback /app/sw360/jwt-keystore.jks
if [ -f /run/secrets/JWT_KEYSTORE ]; then
  cp /run/secrets/JWT_KEYSTORE /etc/sw360/jwt-keystore.jks
  chmod 600 /etc/sw360/jwt-keystore.jks
  echo "Seeded /etc/sw360/jwt-keystore.jks from Docker secret JWT_KEYSTORE."
elif [ -f /etc/sw360/jwt-keystore.jks ]; then
  echo "Using existing /etc/sw360/jwt-keystore.jks from persisted volume."
elif [ -f /app/sw360/jwt-keystore.jks ]; then
  cp /app/sw360/jwt-keystore.jks /etc/sw360/jwt-keystore.jks
  chmod 600 /etc/sw360/jwt-keystore.jks
  echo "Seeded /etc/sw360/jwt-keystore.jks from bundled fallback."
else
  echo "WARNING: No JWT keystore found at /etc/sw360/jwt-keystore.jks and no" \
       "Docker secret JWT_KEYSTORE or bundled fallback at /app/sw360/jwt-keystore.jks." >&2
  echo "WARNING: Authorization server startup may fail if no classpath fallback is available." >&2
fi

# Seed the S/MIME e-mail signing keystore from an optional Docker secret.
# Note that seeding alone does not enable signing: EMAIL_PROPERTIES_SIGNING_KEYSTORE_PATH
# and EMAIL_PROPERTIES_SIGNING_KEYSTORE_PASSWORD must be set as well.
if [ -f /run/secrets/SMIME_KEYSTORE ]; then
  cp /run/secrets/SMIME_KEYSTORE /etc/sw360/smime-keystore.p12
  chmod 600 /etc/sw360/smime-keystore.p12
  echo "Seeded /etc/sw360/smime-keystore.p12 from Docker secret SMIME_KEYSTORE."
fi

# Write configuration from environment variables
/usr/bin/envsubst < /app/sw360/couchdb.properties.template > /etc/sw360/couchdb.properties
/usr/bin/envsubst < /app/sw360/etc_sw360/authorization/application.yml.template > /etc/sw360/authorization/application.yml
/usr/bin/envsubst < /app/sw360/etc_sw360/rest/application.yml.template > /etc/sw360/rest/application.yml
/usr/bin/envsubst < /app/sw360/etc_sw360/sw360.properties.template > /etc/sw360/sw360.properties
/usr/bin/envsubst < /app/sw360/manager/tomcat-users.xml > "$CATALINA_HOME"/conf/tomcat-users.xml

# Wait for DB
test_for_couchdb() {
  curl -s "$COUCHDB_URL"/_up | grep -q '"status":"ok"'
  return $?
}
until test_for_couchdb; do
  >&2 echo "CouchDB is unavailable - sleeping"
  sleep 1
done

# Set the startStopThreads count at run time. More than 6 is very unstable
# Ideally you want it equals to number of CPUs (commented bellow)
#NPROC=$(nproc 2>/dev/null || echo 4)
#START_STOP_THREADS=$(( NPROC > 2 ? NPROC - 2 : 1 ))

START_STOP_THREADS="${START_STOP_THREADS:-4}"
export CATALINA_OPTS="${CATALINA_OPTS:-} -Dtomcat.host.startStopThreads=${START_STOP_THREADS}"

# Clean any stale PID file from prior unclean shutdowns
export CATALINA_PID=/tmp/catalina.pid
rm -f "$CATALINA_PID"

# Pre-stage Thrift backend descriptors before starting Tomcat
/app/sw360/deploy-layers.sh prestage

# Start Tomcat in background and track PID
echo
echo "SW360 configuration complete; Starting up Tomcat with ${START_STOP_THREADS} parallel deploy threads..."
echo
"$CATALINA_HOME"/bin/catalina.sh start

# Forward termination signals cleanly to Tomcat
cleanup() {
  echo "Caught termination signal, stopping Tomcat gracefully..."
  "$CATALINA_HOME"/bin/catalina.sh stop -force || true
  rm -f "$CATALINA_PID"
  exit 0
}
trap cleanup SIGTERM SIGINT

# Start streaming catalina.out in background so startup logs are visible in container logs
tail -n 0 -f "$CATALINA_HOME"/logs/catalina.out 2>/dev/null &
TAIL_PID=$!

# Progressively deploy subsequent dependency layers in order
/app/sw360/deploy-layers.sh

echo "SW360 application stack is fully up and running."

# Keep container attached to catalina.out and monitor Tomcat process lifetime
while [ -f "$CATALINA_PID" ] && kill -0 "$(cat "$CATALINA_PID")" 2>/dev/null; do
  sleep 2
done

# If Tomcat process exited, clean up and exit with same code
if [ -f "$CATALINA_PID" ]; then
  rm -f "$CATALINA_PID"
fi
kill "$TAIL_PID" 2>/dev/null || true
