# Pool Service Deployment

Kubernetes resources for running the pool-service are provided in `kubernetes/pool-service.yaml`.

Apply the manifest once the supporting secrets and config maps exist:

```bash
kubectl apply -f pool-service/deployment/kubernetes/pool-service.yaml
```

Required inputs:
- Secret `pool-service-database` with keys `url`, `username`, `password`
- Config map `kafka-endpoints` with key `bootstrapServers`
