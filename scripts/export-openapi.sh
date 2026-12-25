#!/usr/bin/env sh
# Saves the live OpenAPI spec into docs/ (app must be running on :8080).
set -e
mkdir -p docs
curl -fsS http://localhost:8080/v3/api-docs      -o docs/openapi.json
curl -fsS http://localhost:8080/v3/api-docs.yaml -o docs/openapi.yaml
echo "Saved docs/openapi.json and docs/openapi.yaml"
