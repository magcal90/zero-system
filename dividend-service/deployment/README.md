# Dividend Service Deployment

Kubernetes manifests for the dividend-service live under `kubernetes/dividend-service.yaml`.

Apply after provisioning database credentials and Kafka endpoints:

```bash
kubectl apply -f dividend-service/deployment/kubernetes/dividend-service.yaml
```

Required configuration:
- Secret `dividend-service-database` with keys `url`, `username`, `password`
- Config map `kafka-endpoints` with key `bootstrapServers`
