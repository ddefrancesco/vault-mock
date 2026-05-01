#!/bin/bash

# Script per compilare e creare l'immagine Docker nativa multistage

set -e

PROJECT_VERSION="1.0.2"
DOCKER_REGISTRY="${DOCKER_REGISTRY:-localhost:5000}"
# IMAGE_NAME="${DOCKER_REGISTRY}/ddefrancesco/vault-mock"
IMAGE_NAME="ddefrancesco/vault-mock"

#echo "🔨 Building native image..."

# Compila l'applicazione nativa
#JAVA_HOME="/Users/ddefrancesco/.jbang/cache/jdks/25" ./mvnw clean package -Pnative -DskipTests=true

echo "📦 Building Docker multistage image..."

# Build dell'immagine Docker
docker build \
  -f src/main/docker/Dockerfile.native-multistage \
  -t "${IMAGE_NAME}:${PROJECT_VERSION}" \
  -t "${IMAGE_NAME}:latest" \
  .

echo "✅ Docker image built successfully!"
echo "   Image: ${IMAGE_NAME}:${PROJECT_VERSION}"
echo "   Image: ${IMAGE_NAME}:latest"

# Opzionale: Push dell'immagine
docker push "${IMAGE_NAME}:${PROJECT_VERSION}"
docker push "${IMAGE_NAME}:latest"
