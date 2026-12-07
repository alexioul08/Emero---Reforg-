#!/bin/sh
# Nécessite un JDK 25 et un accès réseau au premier téléchargement Gradle.
# Lance les tests du moteur indépendant puis génère le JAR NeoForge.
set -eu
chmod +x gradlew
./gradlew --no-daemon coreTests jar
