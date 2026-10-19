#!/bin/bash

# Usage: create.sh [PROJECT_ROOT] [WARS_OUTPUT_DIR] [CONTEXT_DESCRIPTOR_DIR] [RUNTIME_WARS_DIR]
#
# Emits a download.sh script on stdout that:
#   * downloads each war from the GitLab Maven repo into WARS_OUTPUT_DIR
#     (preserving the upstream <artifactId>-<version>.war filename),
#   * writes a Tomcat per-context descriptor for each downloaded war under
#     CONTEXT_DESCRIPTOR_DIR as <deploy.name>.xml, pointing at the war path
#     it will have at runtime (RUNTIME_WARS_DIR/<artifactId>-<version>.war).
#
# This decouples Tomcat's context paths (/resource, /authorization, ...) from
# the upstream Maven war filenames, so the URL space is stable across version
# bumps and -rc tags.

if [ -z "$1" ]; then
  PROJECT_ROOT="$(pwd)/../../"
else
  PROJECT_ROOT="$1"
fi
if [ -z "$2" ]; then
  OUTPUT_DIRECTORY="$(pwd)/wars"
else
  OUTPUT_DIRECTORY="$2"
fi
if [ -z "$3" ]; then
  CONTEXT_DIRECTORY="$(pwd)/context-descriptors"
else
  CONTEXT_DIRECTORY="$3"
fi
if [ -z "$4" ]; then
  # Path the war files will live at when Tomcat reads the descriptors.
  # Defaults to OUTPUT_DIRECTORY if the build-time and runtime layouts match.
  RUNTIME_WARS_DIR="$OUTPUT_DIRECTORY"
else
  RUNTIME_WARS_DIR="$4"
fi

# Pin the dependency plugin to the version managed by the root pom so the
# filtered download step never needs plugin version/prefix metadata.
dependency_plugin_version=$(mvn -N -q -DforceStdout help:evaluate \
    -f "$PROJECT_ROOT/pom.xml" -Dexpression=maven-dependency-plugin.version -Dstyle.color=never \
    | sed -r "s/\x1B\[[0-9;]*[mK]//g") || exit 1
if ! [[ "$dependency_plugin_version" =~ ^[0-9][0-9A-Za-z.-]*$ ]]; then
    echo "Could not resolve maven-dependency-plugin.version from $PROJECT_ROOT/pom.xml" >&2
    exit 1
fi

cat <<EOF
#!/bin/bash

# Configuration
GITLAB_REPO_ID="gitlab-maven"
GITLAB_REPO="https://code.siemens.com/api/v4/projects/708/packages/maven"
# Must match the <mirror><id> of the Artifactory mirror in ~/.m2/settings.xml
# (see Dockerfile.internal); remote repository filter files are keyed by it.
MIRROR_REPO_ID="\${MIRROR_REPO_ID:-remote-repos}"
INTERNAL_GROUP_ID="org.eclipse.sw360"
M2_REPO_PATH="\$HOME/.m2/repository"
RRF_DIR="\$HOME/.m2/sw360-remote-repository-filters"
EOF
printf 'PROJECT_ROOT="%s"\n' "$PROJECT_ROOT"
printf 'DEPENDENCY_PLUGIN="org.apache.maven.plugins:maven-dependency-plugin:%s"\n' "$dependency_plugin_version"
printf 'DESTINATION_FOLDER="%s"\n' "$OUTPUT_DIRECTORY"
printf 'CONTEXT_FOLDER="%s"\n' "$CONTEXT_DIRECTORY"
printf 'RUNTIME_WARS_DIR="%s"\n' "$RUNTIME_WARS_DIR"
cat <<EOF

# Create destination folders if they don't exist
mkdir -p "\$DESTINATION_FOLDER" "\$CONTEXT_FOLDER"

# Internal \$INTERNAL_GROUP_ID artifacts only live in the GitLab registry, but
# Maven asks the Artifactory mirror first for every war, pom and parent pom,
# which costs minutes of slow misses per war. Use Maven Resolver remote
# repository filtering (groupId allow-lists) so that:
#   * \$GITLAB_REPO_ID serves only \$INTERNAL_GROUP_ID, and
#   * \$MIRROR_REPO_ID serves only groupIds already cached locally from it
#     (dependency plugin, BOMs imported by the root pom), never
#     \$INTERNAL_GROUP_ID.
# Resolver only filters repositories that have a groupId-<repoId>.txt file.
# With filtering on, a cached artifact is only usable if its origin repo is
# allowed for its groupId, hence the mirror allow-list must cover the cache.
rm -rf "\$RRF_DIR"
mkdir -p "\$RRF_DIR"
RRF_ARGS=(
    -Daether.remoteRepositoryFilter.groupId=true
    -Daether.remoteRepositoryFilter.groupId.basedir="\$RRF_DIR"
)

# Pre-warm (unfiltered): make sure the dependency plugin and the BOMs imported
# by the root pom are in the local repository.
echo "Pre-warming \$DEPENDENCY_PLUGIN and root pom imports"
mvn --no-transfer-progress -q -N -f "\$PROJECT_ROOT/pom.xml" \\
    "\$DEPENDENCY_PLUGIN:help" > /dev/null || {
    echo "Failed to pre-warm \$DEPENDENCY_PLUGIN"
    exit 1
}

# Derive the mirror allow-list from the local repository: every artifact
# directory whose _remote.repositories says it came from \$MIRROR_REPO_ID
# contributes its groupId (<groupPath>/<artifactId>/<version>/). Maven 3.9
# records the origin as "<file>>repoId=", Maven 3.10+ as "<file>>repoId-<hash>=".
mirror_filter="\$RRF_DIR/groupId-\$MIRROR_REPO_ID.txt"
find "\$M2_REPO_PATH" -name _remote.repositories \\
    -exec grep -lE ">\${MIRROR_REPO_ID//./\\\\.}(-[0-9a-f]+)?=" {} + 2>/dev/null \\
    | sed -e "s|^\$M2_REPO_PATH/||" -e 's|/[^/]*/[^/]*/_remote\.repositories\$||' -e 's|/|.|g' \\
    | grep -vxF "\$INTERNAL_GROUP_ID" | sort -u > "\$mirror_filter"
if [ ! -s "\$mirror_filter" ]; then
    echo "No artifacts cached from repository '\$MIRROR_REPO_ID' under \$M2_REPO_PATH."
    echo "Check that MIRROR_REPO_ID matches the mirror id in ~/.m2/settings.xml."
    exit 1
fi
echo "Allowing \$(wc -l < "\$mirror_filter") groupIds from \$MIRROR_REPO_ID, only \$INTERNAL_GROUP_ID from \$GITLAB_REPO_ID"
printf '%s\n' "\$INTERNAL_GROUP_ID" > "\$RRF_DIR/groupId-\$GITLAB_REPO_ID.txt"

# Download a war from the GitLab Maven repo into \$DESTINATION_FOLDER under its
# upstream filename (<artifactId>-<version>.war) and write a Tomcat per-context
# descriptor file \$CONTEXT_FOLDER/<context_path>.xml that mounts it at the
# given context path (e.g. resource, authorization).
download_and_generate_context() {
    local artifact="\$1"
    local context_path="\$2"

    echo "Downloading artifact: \$artifact"

    mvn --no-transfer-progress "\${RRF_ARGS[@]}" "\$DEPENDENCY_PLUGIN:get" \\
        -Dartifact="\$artifact" \\
        -Dtransitive=false \\
        -DremoteRepositories=\$GITLAB_REPO_ID::::\$GITLAB_REPO

    if [ \$? -ne 0 ]; then
        echo "Failed to download artifact: \$artifact"
        return 1
    fi

    local groupId=\$(echo "\$artifact" | cut -d':' -f1)
    local artifactId=\$(echo "\$artifact" | cut -d':' -f2)
    local version=\$(echo "\$artifact" | cut -d':' -f3)
    local packaging=\$(echo "\$artifact" | cut -d':' -f4)

    local group_path=\$(echo "\$groupId" | tr '.' '/')
    local upstream_filename="\$artifactId-\$version.\$packaging"
    local artifact_path="\$M2_REPO_PATH/\$group_path/\$artifactId/\$version/\$upstream_filename"

    if [ ! -f "\$artifact_path" ]; then
        echo "Downloaded artifact not found at expected location: \$artifact_path"
        return 1
    fi

    if [ -z "\$context_path" ]; then
        echo "Refusing to deploy \$upstream_filename without a context path"
        return 1
    fi

    # Copy war to the wars/ output dir under its upstream filename.
    local target_war="\$DESTINATION_FOLDER/\$upstream_filename"
    echo "Copying \$artifact_path -> \$target_war"
    cp "\$artifact_path" "\$target_war" || {
        echo "Failed to copy war for \$artifact"
        return 1
    }

    # Write the matching Tomcat per-context descriptor. The filename (sans .xml)
    # becomes the URL context path. docBase points at where the war will live
    # at runtime, which may differ from the build-time copy location.
    local descriptor="\$CONTEXT_FOLDER/\$context_path.xml"
    cat > "\$descriptor" <<XMLEOF
<?xml version="1.0" encoding="UTF-8"?>
<!-- Auto-generated by sw360portal/utils/internal/create.sh -->
<Context docBase="\$RUNTIME_WARS_DIR/\$upstream_filename" reloadable="false" />
XMLEOF

    echo "Wrote context descriptor \$descriptor (path=/\$context_path -> \$RUNTIME_WARS_DIR/\$upstream_filename)"
}

EOF

# Resolve REST modules from Maven rather than scanning inactive source directories.
rest_modules=$(mvn -N -q -DforceStdout help:evaluate \
    -f "$PROJECT_ROOT/rest/pom.xml" -Dexpression=project.modules -Dstyle.color=never) || exit 1
mapfile -t rest_module_names < <(printf '%s\n' "$rest_modules" \
    | sed -n 's/.*<string>\([^<]*\)<\/string>.*/\1/p')
if [ "${#rest_module_names[@]}" -eq 0 ]; then
    echo "No active REST modules resolved from $PROJECT_ROOT/rest/pom.xml" >&2
    exit 1
fi
war_roots=("$PROJECT_ROOT/backend")
for module in "${rest_module_names[@]}"; do
    war_roots+=("$PROJECT_ROOT/rest/$module")
done

# For each active war pom, resolve the GAV + canonical context path (<deploy.name>)
# and emit a download_and_generate_context call. War modules that do not
# declare a <deploy.name> are skipped with a warning (they have no stable
# public URL anyway).
find "${war_roots[@]}" -name "pom.xml" -exec bash -c '
    if grep -q "<packaging>war</packaging>" {}; then
        response=$(echo "\${project.groupId}:\${project.artifactId}:\${project.version}:war \${deploy.name}" | mvn -N -q -DforceStdout help:evaluate -f {} -Dstyle.color=never 2>/dev/null | sed -r "s/\x1B\[[0-9;]*[mK]//g")
        artifact=$(echo $response | awk -F " " "{print \$1}")
        context_path=$(echo $response | awk -F " " "{print \$2}")
        if [ -z "$context_path" ] || [ "$context_path" = "null object or invalid expression" ]; then
            echo "# WARN: {} declares <packaging>war</packaging> but no <deploy.name>; skipping" 1>&2
            exit 0
        fi
        echo "download_and_generate_context \"$artifact\" \"$context_path\" || exit 1"
    fi
' \;
