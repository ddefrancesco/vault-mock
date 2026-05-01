# Vault Mock - Docker & Kubernetes

## Build Docker Nativo Multistage

### Prerequisiti
- Docker 20.10+
- Maven 3.8+
- Java 25 (jbang)

### Build dell'immagine

```bash
# Metodo 1: Script automatico
chmod +x docker-build.sh
./docker-build.sh

# Metodo 2: Manuale
JAVA_HOME="/Users/ddefrancesco/.jbang/cache/jdks/25" ./mvnw clean package -Pnative -DskipTests=true
docker build -f src/main/docker/Dockerfile.native-multistage -t vault-mock:1.0.0 .
```

### Esecuzione locale con Docker

```bash
# Esegui il container
docker run -d \
  -p 9001:9001 \
  -p 8080:8080 \
  --name vault-mock \
  vault-mock:1.0.0

# Verifica che sia in esecuzione
docker ps | grep vault-mock

# Visualizza i log
docker logs -f vault-mock
```

### Test dell'applicazione

```bash
# HTTP health check
curl http://localhost:8080/q/health

# gRPC call con grpcurl
grpcurl -plaintext \
  -d '{"type": "symmetric", "parameters": {"algorithm": "AES", "keySize": "256", "format": "BASE64"}}' \
  localhost:9001 hello.HelloGrpc/Generate

# Oppure con Postman (vedi README.md)
```

---

## Deployment Kubernetes

### Prerequisiti
- Kubernetes 1.21+
- kubectl configurato
- Registry Docker

### File di configurazione

```
k8s/
├── namespace.yaml      # Namespace vault-mock
├── configmap.yaml      # Configurazione dell'applicazione
├── deployment.yaml     # Deployment con 2 replicas
├── service.yaml        # ClusterIP service + headless service
├── hpa.yaml           # Horizontal Pod Autoscaler (2-5 replicas)
├── ingress.yaml       # Ingress con TLS (opzionale)
└── deploy.sh          # Script di deployment
```

### Deploy su Kubernetes

```bash
# Metodo 1: Script automatico
chmod +x k8s/deploy.sh
./k8s/deploy.sh

# Metodo 2: Apply manuale
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/configmap.yaml
kubectl apply -f k8s/deployment.yaml
kubectl apply -f k8s/service.yaml
kubectl apply -f k8s/hpa.yaml
kubectl apply -f k8s/ingress.yaml
```

### Verificare il deployment

```bash
# Status dei pod
kubectl get pods -n vault-mock

# Dettagli del deployment
kubectl describe deployment vault-mock -n vault-mock

# Visualizzare i service
kubectl get svc -n vault-mock

# Visualizzare i log
kubectl logs -n vault-mock -l app=vault-mock -f
```

### Port forwarding per testing

```bash
# gRPC (porta 9001)
kubectl port-forward -n vault-mock svc/vault-mock 9001:9001

# HTTP (porta 8080)
kubectl port-forward -n vault-mock svc/vault-mock 8080:8080
```

### Scalabilità

```bash
# Manuale scaling
kubectl scale deployment vault-mock -n vault-mock --replicas=3

# Verificare HPA
kubectl get hpa -n vault-mock

# Monitorare autoscaling
kubectl get hpa -n vault-mock -w
```

---

## Configurazione Avanzata

### Variabili d'ambiente

```yaml
# Modificare in k8s/configmap.yaml
QUARKUS_LOG_LEVEL: INFO
QUARKUS_GRPC_SERVER_PORT: 9001
QUARKUS_HTTP_PORT: 8080
JAVA_OPTS: -Xms128m -Xmx512m
```

### Risorse CPU/Memoria

Modificare in `k8s/deployment.yaml`:

```yaml
resources:
  requests:
    cpu: 100m      # Richiesta di CPU
    memory: 128Mi   # Richiesta di memoria
  limits:
    cpu: 500m      # Limite CPU
    memory: 512Mi   # Limite memoria
```

### Network Policy

```bash
# Disabilitare ingress da altri namespace
kubectl apply -f - <<EOF
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: vault-mock-deny-ingress
  namespace: vault-mock
spec:
  podSelector:
    matchLabels:
      app: vault-mock
  policyTypes:
  - Ingress
  ingress:
  - from:
    - namespaceSelector:
        matchLabels:
          name: vault-mock
EOF
```

---

## Troubleshooting

### Pod non avvia
```bash
kubectl describe pod -n vault-mock <pod-name>
kubectl logs -n vault-mock <pod-name>
```

### Errori di health check
```bash
# Test manuale
kubectl exec -it -n vault-mock <pod-name> -- curl http://localhost:8080/q/health
```

### Problemi di connettività gRPC
```bash
# Verifica servizio
kubectl get endpoints -n vault-mock vault-mock

# Test connessione
kubectl exec -it -n vault-mock <pod-name> -- grpcurl localhost:9001 list
```

---

## CI/CD Integration

### GitHub Actions (esempio)

```yaml
name: Build and Deploy

on: [push]

jobs:
  build-and-deploy:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2
      
      - name: Build Docker Image
        run: |
          docker build -f src/main/docker/Dockerfile.native-multistage \
            -t vault-mock:${{ github.sha }} .
      
      - name: Push to Registry
        run: |
          docker tag vault-mock:${{ github.sha }} vault-mock:latest
          docker push vault-mock:${{ github.sha }}
      
      - name: Deploy to K8s
        run: ./k8s/deploy.sh
```

---

## Performance

### Dimensioni dell'immagine
- **Immagine base**: ~600 MB
- **Build nativa**: Ridotto a ~100-150 MB
- **Startup time**: ~100-200 ms

### Monitoraggio

```bash
# Metriche CPU/Memoria
kubectl top pods -n vault-mock
kubectl top nodes
```
