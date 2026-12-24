#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"

# Docker may map its build user to `nobody` on NTFS. A permissive umask keeps
# generated classes and folders writable by IntelliJ regardless of that mapping.
docker run --rm \
  --env HOME=/tmp/maven-home \
  --volume "$PROJECT_DIR:/workspace" \
  --volume bashabondhu-maven-cache:/maven-cache \
  --workdir /workspace \
  --entrypoint sh \
  maven:3.9.11-eclipse-temurin-21 \
  -c 'umask 000; exec mvn -Dmaven.repo.local=/maven-cache/repository "$@"' \
  backend-build "$@"
