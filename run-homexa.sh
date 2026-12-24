#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
echo "Starting Homexa Website at http://localhost:8080/ (Demo Profile)..."
java -jar target/homexa-1.0.0.jar --spring.profiles.active=demo
