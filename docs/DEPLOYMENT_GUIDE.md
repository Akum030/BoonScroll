# BoonScroll Deployment Guide

## Prerequisites

- Node.js 18+
- Docker & Docker Compose
- Elasticsearch 8.x
- Redis 7.x
- Google Cloud Service Account (for Google Docs access)
- OpenAI API Key

## Quick Start with Docker

### 1. Clone and Setup

```bash
cd backend/boonscroll-api
cp .env.example .env
```

### 2. Docker Compose

Create `docker-compose.yml`:

```yaml
version: '3.8'

services:
  elasticsearch:
    image: docker.elastic.co/elasticsearch/elasticsearch:8.11.0
    environment:
      - discovery.type=single-node
      - xpack.security.enabled=false
      - "ES_JAVA_OPTS=-Xms512m -Xmx512m"
    ports:
      - "9200:9200"
    volumes:
      - esdata:/usr/share/elasticsearch/data
    healthcheck:
      test: curl -s http://localhost:9200 >/dev/null || exit 1
      interval: 30s
      timeout: 10s
      retries: 5

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"
    volumes:
      - redisdata:/data
    command: redis-server --appendonly yes

  api:
    build: .
    ports:
      - "3000:3000"
    environment:
      - NODE_ENV=production
      - ELASTICSEARCH_URL=http://elasticsearch:9200
      - REDIS_URL=redis://redis:6379
    depends_on:
      elasticsearch:
        condition: service_healthy
      redis:
        condition: service_started
    restart: unless-stopped

  scheduler:
    build: .
    command: npm run scheduler
    environment:
      - NODE_ENV=production
      - ELASTICSEARCH_URL=http://elasticsearch:9200
      - REDIS_URL=redis://redis:6379
    depends_on:
      - elasticsearch
      - redis
    restart: unless-stopped

volumes:
  esdata:
  redisdata:
```

### 3. Dockerfile

Create `Dockerfile`:

```dockerfile
FROM node:18-alpine

WORKDIR /app

COPY package*.json ./
RUN npm ci --only=production

COPY dist ./dist

EXPOSE 3000

CMD ["node", "dist/server.js"]
```

### 4. Build and Run

```bash
# Build TypeScript
npm run build

# Start with Docker Compose
docker-compose up -d

# Check logs
docker-compose logs -f api
```

## Production Deployment (Cloud)

### Azure Container Apps (Recommended)

1. **Create Resources**:
```bash
az group create --name boonscroll-rg --location eastus

# Container Apps Environment
az containerapp env create \
  --name boonscroll-env \
  --resource-group boonscroll-rg \
  --location eastus

# Deploy API
az containerapp create \
  --name boonscroll-api \
  --resource-group boonscroll-rg \
  --environment boonscroll-env \
  --image your-registry/boonscroll-api:latest \
  --target-port 3000 \
  --ingress external \
  --min-replicas 2 \
  --max-replicas 10
```

2. **Use Azure Cache for Redis**:
```bash
az redis create \
  --name boonscroll-cache \
  --resource-group boonscroll-rg \
  --location eastus \
  --sku Basic \
  --vm-size c0
```

3. **Use Elastic Cloud or Azure Cognitive Search**:
   - Elastic Cloud: https://cloud.elastic.co
   - Or Azure Cognitive Search for managed service

### AWS Deployment

1. **ECS with Fargate**:
```bash
# Create cluster
aws ecs create-cluster --cluster-name boonscroll

# Create task definition and service
aws ecs create-service \
  --cluster boonscroll \
  --service-name boonscroll-api \
  --task-definition boonscroll-api:1 \
  --desired-count 2 \
  --launch-type FARGATE
```

2. **Use ElastiCache for Redis**
3. **Use Amazon OpenSearch for Elasticsearch**

## Scaling Configuration

### Horizontal Scaling

```yaml
# Kubernetes HPA
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata:
  name: boonscroll-api-hpa
spec:
  scaleTargetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: boonscroll-api
  minReplicas: 3
  maxReplicas: 50
  metrics:
  - type: Resource
    resource:
      name: cpu
      target:
        type: Utilization
        averageUtilization: 70
```

### Elasticsearch Scaling

For 1M+ users:
```json
{
  "settings": {
    "number_of_shards": 10,
    "number_of_replicas": 2
  }
}
```

## SSL/TLS Setup

### Using Nginx

```nginx
server {
    listen 443 ssl http2;
    server_name api.boonscroll.in;

    ssl_certificate /etc/ssl/certs/boonscroll.crt;
    ssl_certificate_key /etc/ssl/private/boonscroll.key;

    location / {
        proxy_pass http://localhost:3000;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection 'upgrade';
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_cache_bypass $http_upgrade;
    }
}
```

## Monitoring

### Prometheus Metrics

Add to API:
```typescript
import promClient from 'prom-client';

const httpRequestDuration = new promClient.Histogram({
  name: 'http_request_duration_seconds',
  help: 'Duration of HTTP requests in seconds',
  labelNames: ['method', 'route', 'status'],
});
```

### Health Checks

```bash
# API Health
curl https://api.boonscroll.in/api/v1/health

# Elasticsearch Health
curl http://elasticsearch:9200/_cluster/health

# Redis Health
redis-cli ping
```

## Backup Strategy

### Elasticsearch Snapshots

```bash
# Create repository
PUT _snapshot/boonscroll_backup
{
  "type": "s3",
  "settings": {
    "bucket": "boonscroll-backups"
  }
}

# Create snapshot
PUT _snapshot/boonscroll_backup/snapshot_1
```

### Redis Persistence

```conf
# redis.conf
appendonly yes
appendfsync everysec
```

## Troubleshooting

### Common Issues

1. **Elasticsearch connection refused**:
   - Check if ES is running: `curl localhost:9200`
   - Verify network settings in Docker

2. **Redis timeout**:
   - Check Redis memory: `redis-cli info memory`
   - Increase maxmemory if needed

3. **API slow responses**:
   - Check ES query performance
   - Verify Redis cache hit rate
   - Scale horizontally

### Logs

```bash
# API logs
docker-compose logs -f api | jq

# Elasticsearch logs
docker-compose logs -f elasticsearch

# Scheduler logs
docker-compose logs -f scheduler
```

## Security Checklist

- [ ] Enable Elasticsearch security
- [ ] Use Redis AUTH
- [ ] Set up API rate limiting
- [ ] Configure CORS properly
- [ ] Use HTTPS everywhere
- [ ] Rotate API keys regularly
- [ ] Monitor for anomalies
