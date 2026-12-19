#!/usr/bin/env bash
# Tests metascraper-lite and publishes it to the local Maven repository (~/.m2), where apps
# that list mavenLocal() pick it up as com.mohannedabuhassira:metascraper-lite:<VERSION_NAME>.
set -euo pipefail

cd "$(dirname "$0")/.."

./gradlew :metascraper-lite:test :metascraper-lite:publishToMavenLocal

version=$(grep '^VERSION_NAME=' gradle.properties | cut -d= -f2)
echo "Published com.mohannedabuhassira:metascraper-lite:$version to ~/.m2/repository"
