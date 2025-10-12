# Settlement Service Deployment

Deploy the settlement-service via the manifest in `kubernetes/settlement-service.yaml`.

```bash
kubectl apply -f settlement-service/deployment/kubernetes/settlement-service.yaml
```

Prerequisites:
- Secret `settlement-service-database` containing `url`, `username`, `password`
- Config map `kafka-endpoints` with key `bootstrapServers`
