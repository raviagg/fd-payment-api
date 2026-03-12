# Architecture Overview (Scaffold)

This file links infra and testing scaffolds until implementation begins.

## Delivery stack

- CI: Jenkins (`ci/jenkins/Jenkinsfile`)
- Containerization: Docker (`deploy/docker/Dockerfile`)
- Orchestration: Kubernetes (`deploy/k8s/base/`)
- Packaging: Helm (`deploy/helm/payment-api/`)
- GitOps: ArgoCD (`deploy/argo/payment-api-application.yaml`)

## Testing stack

- Unit: `tests/unit/`
- Integration (Testcontainers): `tests/integration/`
- End-to-end: `tests/e2e/`
- Performance (k6): `tests/performance/k6/`
