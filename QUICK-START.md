# Quick Start Guide - Docker & Kubernetes

## 🚀 Quick Start Docker Compose

```bash
# Build e avvia con docker-compose
docker-compose up -d

# Verifica che sia in esecuzione
docker-compose ps

# Visualizza log
docker-compose logs -f vault-mock

# Stop
docker-compose down
```

## 🔨 Build Docker Nativo Multistage

### Step 1: Compila il codice nativo
```bash
chmod +x docker-build.sh
./docker-build.sh
```

Questo chiama:
```bash
JAVA_HOME="/Users/ddefrancesco/.jbang/cache/jdks/25" ./mvnw clean package -Pnative -DskipTests=true
docker build -f src/main/docker/Dockerfile.native-multistage -t vault-mock:1.0.0 .
```

### Step 2: Verifica l'immagine
```bash
docker images | grep vault-mock
docker run -p 9001:9001 -p 8080:8080 vault-mock:1.0.0
```

---

## ☸️ Deploy Kubernetes

### Step 1: Deploy automatico
```bash
chmod +x k8s/deploy.sh
./k8s/deploy.sh
```

### Step 2: Verifica il deployment
```bash
kubectl get pods -n vault-mock
kubectl get svc -n vault-mock
```

### Step 3: Port forward per testing
```bash
# Terminal 1 - gRPC
kubectl port-forward -n vault-mock svc/vault-mock 9001:9001

# Terminal 2 - HTTP
kubectl port-forward -n vault-mock svc/vault-mock 8080:8080
```

---

## 🧪 Test API

### Test HTTP Health
```bash
curl http://localhost:8080/q/health
```

### Test gRPC con Postman
- URL: `localhost:9001`
- Method: `Generate`
- Service: `hello.HelloGrpc`
- Payload:
```json
{
  "type": "symmetric",
  "parameters": {
    "algorithm": "AES",
    "keySize": "256",
    "format": "BASE64"
  }
}
```

### Test gRPC con grpcurl
```bash
grpcurl -plaintext \
  -d '{"type": "symmetric", "parameters": {"algorithm": "AES", "keySize": "256", "format": "BASE64"}}' \
  localhost:9001 hello.HelloGrpc/Generate
```

---

## 📊 Monitoring

```bash
# CPU/Memory usage
kubectl top pods -n vault-mock
kubectl top nodes

# Logs
kubectl logs -n vault-mock -l app=vault-mock -f

# Events
kubectl get events -n vault-mock --sort-by='.lastTimestamp'

# HPA status
kubectl get hpa -n vault-mock -w
```

---

## 🧹 Cleanup

```bash
# Docker
docker-compose down
docker rmi vault-mock:1.0.0

# Kubernetes
kubectl delete namespace vault-mock
```

---

## 📁 File Structure

```
vault-mock/
├── src/main/docker/
│   ├── Dockerfile.native-multistage    ← Build nativo multistage
│   ├── Dockerfile.native               ← Build nativo semplice
│   ├── Dockerfile.jvm                  ← Build JVM
│   └── Dockerfile.legacy-jar           ← Build JAR legacy
├── k8s/
│   ├── namespace.yaml                  ← Namespace
│   ├── configmap.yaml                  ← Config
│   ├── deployment.yaml                 ← Deployment (2 replicas)
│   ├── service.yaml                    ← Services (ClusterIP + headless)
│   ├── hpa.yaml                        ← Autoscaling (2-5 replicas)
│   ├── ingress.yaml                    ← Ingress (TLS ready)
│   └── deploy.sh                       ← Script deploy automatico
├── docker-build.sh                     ← Script build Docker
├── docker-compose.yml                  ← Docker Compose
├── README-DOCKER-K8S.md                ← Documentazione completa
└── QUICK-START.md                      ← Questo file
```
