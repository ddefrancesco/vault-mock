#!/bin/bash

# Script per deployare l'applicazione su Kubernetes

set -e

NAMESPACE="vault-mock"
IMAGE_VERSION="${1:-1.0.0}"
DOCKER_REGISTRY="${DOCKER_REGISTRY:-localhost:5000}"

echo "📋 Deploying vault-mock to Kubernetes..."

# Crea/aggiorna il ConfigMap Nginx
# echo "⚙️  Applying ConfigMap..."
# kubectl apply -f k8s/nginx-configmap.yaml

# Crea il namespace se non esiste
echo "📁 Creating namespace..."
kubectl apply -f k8s/namespace.yaml

# Crea/aggiorna il ConfigMap
echo "⚙️  Applying ConfigMap..."
kubectl apply -f k8s/configmap.yaml

# Crea/aggiorna il Deployment
echo "🚀 Applying Deployment..."
kubectl apply -f k8s/deployment.yaml

# Crea/aggiorna i Service
echo "🌐 Applying Services..."
kubectl apply -f k8s/service.yaml

# Crea/aggiorna i Service
echo "🌐 Applying gRPC Services..."
kubectl apply -f k8s/service-grpc.yaml
# Crea/aggiorna HPA
# echo "📈 Applying HPA..."
# kubectl apply -f k8s/hpa.yaml

# Crea/aggiorna Ingress
echo "🔗 Applying Ingress..."
kubectl apply -f k8s/ingress.yaml

# Crea/aggiorna Ingress
# echo "🔗 Applying Ingress gRCP..."
# kubectl apply -f k8s/ingress-grpc.yaml

# Crea/aggiorna IngressRoute
# echo "🔗 Applying IngressRoute gRCP..."
# kubectl apply -f k8s/grpc-service-ingressroute.yaml

echo ""
echo "✅ Deployment completed!"
echo ""
echo "📊 Pod Status:"
kubectl get pods -n ${NAMESPACE}

echo ""
echo "🌐 Services:"
kubectl get svc -n ${NAMESPACE}

echo ""
echo "💡 Useful commands:"
echo "   Port forward gRPC: kubectl port-forward -n ${NAMESPACE} svc/vault-mock 9000:9000"
echo "   Port forward HTTP: kubectl port-forward -n ${NAMESPACE} svc/vault-mock 8080:8080"
echo "   View logs:        kubectl logs -n ${NAMESPACE} -l app=vault-mock -f"
echo "   Check status:     kubectl get all -n ${NAMESPACE}"
