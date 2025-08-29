# 🚀 S3-like Distributed Object Store

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-green.svg)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Docker](https://img.shields.io/badge/Docker-Required-blue.svg)](https://www.docker.com/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue.svg)](https://www.postgresql.org/)
[![Redis](https://img.shields.io/badge/Redis-7-red.svg)](https://redis.io/)

> **Enterprise-grade distributed object storage system** built with Java Spring Boot, designed for high availability, scalability, and performance. Inspired by Amazon S3 architecture with modern distributed systems patterns.

## ✨ Features

- 🔄 **Horizontal Scalability** - Multi-node storage with automatic replication
- 🛡️ **High Availability** - Health-based replica selection and fault tolerance  
- ⚡ **Performance Optimized** - L1 caching, range reads, and parallel processing
- 🔒 **Production Ready** - Distributed locking, WAL, and garbage collection
- 🌐 **HTTP Range Support** - Efficient streaming for large files
- 🏢 **Multi-tenant** - Bucket isolation and namespace management
- 📊 **Health Monitoring** - Real-time node health tracking
- 🔧 **Easy Deployment** - Docker Compose setup with minimal configuration

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                        File Service                             │
│  ┌─────────────┐  ┌─────────────┐  ┌───────────────┐            │
│  │   REST API  │  │   Cache     │  │  Metadata     │            │
│  │   Gateway   │  │  (Caffeine) │  │   (PostgreSQL)│            │
│  └─────────────┘  └─────────────┘  └───────────────┘            │
│           │               │               │                     │
│           └───────────────┼───────────────┘                     │
│                           │                                     │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐              │
│  │   Redis     │  │ ZooKeeper   │  │   WAL       │              │
│  │ (Block Map) │  │ (Locks)     │  │ (Durability)│              │
│  └─────────────┘  └─────────────┘  └─────────────┘              │
└─────────────────────────────────────────────────────────────────┘
                                │
                    ┌───────────┼───────────┐
                    │           │           │
        ┌───────────▼──┐ ┌──────▼──────┐ ┌──▼──────────┐
        │ Storage Node │ │ Storage Node│ │ Storage Node│
        │     1        │ │     2       │ │     3       │
        │              │ │             │ │             │
        │ ┌──────────┐ │ │ ┌──────────┐│ │ ┌──────────┐│
        │ │  Block   │ │ │ │  Block   ││ │ │  Block   ││
        │ │  Store   │ │ │ │  Store   ││ │ │  Store   ││
        │ └──────────┘ │ │ └──────────┘│ │ └──────────┘│
        └──────────────┘ └─────────────┘ └─────────────┘
```

## 🚀 Quick Start

### Prerequisites

- **Java 21+** - [Download](https://adoptium.net/)
- **Docker & Docker Compose** - [Install](https://docs.docker.com/compose/install/)
- **Maven 3.6+** - [Install](https://maven.apache.org/install.html)

### 🐳 One-Command Setup

```bash
# Clone the repository
git clone https://github.com/Rahul-Rajpurohitk/S3-like-file-storage-system.git
cd s3-object-store

# Start everything with Docker Compose
docker compose up -d

# Build and run the application
./mvnw clean package -DskipTests

# Start storage nodes (in separate terminals)
java -jar storage-node/target/storage-node-0.1.0.jar --server.port=9091 --storage.root=./data/storage1 &
java -jar storage-node/target/storage-node-0.1.0.jar --server.port=9092 --storage.root=./data/storage2 &
java -jar storage-node/target/storage-node-0.1.0.jar --server.port=9093 --storage.root=./data/storage3 &

# Start file service
java -jar file-service/target/file-service-0.1.0.jar
```

### ✅ Verify Installation

```bash
# Test bucket creation
curl -X POST "http://localhost:8080/api/buckets?name=test-bucket"

# Test bucket listing
curl "http://localhost:8080/api/buckets"

# Expected: [{"name":"test-bucket","createdAt":"..."}]
```

## 📡 API Reference

### Base URL
```
http://localhost:8080/api
```

### 🔗 Bucket Operations

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/buckets?name={bucket}` | Create bucket |
| `GET` | `/api/buckets` | List all buckets |
| `DELETE` | `/api/buckets?name={bucket}` | Delete bucket (empty only) |

**Example:**
```bash
# Create bucket
curl -X POST "http://localhost:8080/api/buckets?name=my-bucket"

# List buckets
curl "http://localhost:8080/api/buckets"
```

### 📁 Directory Operations

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/directories?bucket={bucket}&path={path}` | Create directory |
| `GET` | `/api/directories?bucket={bucket}&path={path}` | List directory contents |

**Example:**
```bash
# Create directory
curl -X POST "http://localhost:8080/api/directories?bucket=my-bucket&path=/documents/"

# List contents
curl "http://localhost:8080/api/directories?bucket=my-bucket&path=/documents/"
```

### 📄 File Operations

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/files?bucket={bucket}&key={key}` | Upload file (multipart) |
| `GET` | `/api/files?bucket={bucket}&key={key}` | Download file |
| `DELETE` | `/api/files?bucket={bucket}&key={key}` | Delete file |

**Example:**
```bash
# Upload file
curl -X POST "http://localhost:8080/api/files?bucket=my-bucket&key=/documents/file.txt" \
  -F "file=@/path/to/local/file.txt"

# Download file
curl "http://localhost:8080/api/files?bucket=my-bucket&key=/documents/file.txt" \
  -o downloaded-file.txt

# Download with range (streaming)
curl -H "Range: bytes=0-1023" \
  "http://localhost:8080/api/files?bucket=my-bucket&key=/video.mp4"
```

## ⚙️ Configuration

### File Service (`file-service/src/main/resources/application.yml`)

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/objstore
    username: postgres
    password: postgres
  jpa:
    hibernate:
      ddl-auto: create-drop
    show-sql: false

objstore:
  chunk:
    size-bytes: 67108864  # 64MB block size
  replication:
    factor: 3             # Number of replicas
    quorum: 2             # Minimum replicas for write success
  cache:
    blocks:
      maxEntries: 1000    # L1 cache size
      expireAfterAccess: 300s
  storageNodes:
    - "http://localhost:9091"
    - "http://localhost:9092"
    - "http://localhost:9093"

logging:
  level:
    com.example.objstore: INFO
```

### Environment Variables

```bash
# Override configuration
export OBJSTORE_CHUNK_SIZE_BYTES=33554432  # 32MB blocks
export OBJSTORE_REPLICATION_FACTOR=5
export OBJSTORE_REPLICATION_QUORUM=3
export SERVER_PORT=8080
```

## 🔧 Development

### Project Structure

```
objstore/
├── 📁 file-service/                 # Main API service
│   ├── 📁 config/                   # Configuration classes
│   ├── 📁 entity/                   # JPA entities
│   ├── 📁 kv/                       # Key-value operations
│   ├── 📁 lock/                     # Distributed locking
│   ├── 📁 net/                      # Network clients
│   ├── 📁 repo/                     # Repository interfaces
│   ├── 📁 service/                  # Business logic
│   ├── 📁 util/                     # Utility classes
│   └── 📁 web/                      # REST controllers
├── 📁 storage-node/                 # Block storage service
│   └── 📁 web/                      # Block API endpoints
├── 🐳 docker-compose.yml           # Infrastructure setup
├── 📄 pom.xml                      # Parent POM
└── 📖 README.md                    # This file
```

### 🛠️ Running in IDE

#### IntelliJ IDEA
1. **Import** as Maven project
2. **Start infrastructure**: `docker compose up -d`
3. **Run StorageNodeApp** with VM options:
   - `--server.port=9091 --storage.root=./data/storage1`
   - Repeat for ports 9092, 9093
4. **Run ObjstoreFileServiceApp**

#### Eclipse
1. **Import** as Maven project
2. **Configure** run configurations similar to IntelliJ
3. **Start** services following the same steps

### 🧪 Testing

```bash
# Unit tests
./mvnw test

# Integration tests
docker compose up -d
./mvnw verify

# Manual testing
curl -X POST "http://localhost:8080/api/files?bucket=test&key=/test.txt" \
  -F "file=@/tmp/test.txt"
```

## 📊 Performance Tuning

### Block Size Optimization

| Block Size | Pros | Cons |
|------------|------|------|
| **16-32MB** | ✅ Faster uploads<br>✅ Better parallelization<br>✅ Lower memory | ❌ More metadata overhead<br>❌ More network requests |
| **64-128MB** | ✅ Better compression<br>✅ Fewer metadata ops<br>✅ Better for large files | ❌ Higher memory usage<br>❌ Slower for small files |

### Replication Strategies

```yaml
# High Availability (5 replicas, quorum 3)
objstore:
  replication:
    factor: 5
    quorum: 3

# Balanced (3 replicas, quorum 2) - DEFAULT
objstore:
  replication:
    factor: 3
    quorum: 2

# Cost Optimized (2 replicas, quorum 1)
objstore:
  replication:
    factor: 2
    quorum: 1
```

### Cache Configuration

```yaml
# High Performance
objstore:
  cache:
    blocks:
      maxEntries: 10000
      expireAfterAccess: 600s

# Memory Efficient
objstore:
  cache:
    blocks:
      maxEntries: 100
      expireAfterAccess: 60s
```

## 🔍 Monitoring & Health

### Health Checks

```bash
# File Service
curl "http://localhost:8080/actuator/health"

# Storage Nodes
curl "http://localhost:9091/actuator/health"
curl "http://localhost:9092/actuator/health"
curl "http://localhost:9093/actuator/health"
```

### Metrics

```bash
# All metrics
curl "http://localhost:8080/actuator/metrics"

# Specific metrics
curl "http://localhost:8080/actuator/metrics/jvm.memory.used"
curl "http://localhost:8080/actuator/metrics/process.cpu.usage"
```

### Logs

```bash
# File Service logs
tail -f logs/file-service.log

# Storage Node logs
tail -f logs/storage-node-9091.log
```

## 🚨 Troubleshooting

### Common Issues

| Issue | Error | Solution |
|-------|-------|----------|
| **Port in use** | `Port 8080 is already in use` | `lsof -i :8080` then `kill -9 <PID>` |
| **DB connection** | `Connection to PostgreSQL failed` | `docker compose restart postgres` |
| **Storage unreachable** | `No healthy replicas for block` | Check node health: `curl localhost:9091/actuator/health` |
| **High memory** | OOM errors, slow performance | Reduce cache size or increase JVM heap |

### Debug Mode

```yaml
logging:
  level:
    com.example.objstore: DEBUG
    org.springframework.web: DEBUG
```

## 🔮 Roadmap

### 🎯 Upcoming Features

- 🔐 **Authentication & Authorization**
  - JWT-based authentication
  - Role-based access control
  - S3-compatible signatures (SigV4)

- 🗄️ **Advanced Storage**
  - Erasure coding for data protection
  - Tiered storage (hot/cold)
  - Data compression

- ⚡ **Performance**
  - Range prefetching for streaming
  - Multi-part upload support
  - Background replication

- 📈 **Monitoring**
  - Prometheus metrics
  - Grafana dashboards
  - Distributed tracing

- 🌍 **Scalability**
  - Service discovery integration
  - Load balancing
  - Multi-region support

## 🤝 Contributing

We welcome contributions! Please see our [Contributing Guide](CONTRIBUTING.md) for details.

### Quick Start for Contributors

1. **Fork** the repository
2. **Create** a feature branch: `git checkout -b feature/amazing-feature`
3. **Commit** your changes: `git commit -m 'Add amazing feature'`
4. **Push** to the branch: `git push origin feature/amazing-feature`
5. **Open** a Pull Request

### Code Style

- Follow Java coding conventions
- Use meaningful variable and method names
- Add comprehensive unit tests
- Include JavaDoc for public APIs

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🆘 Support

- 🐛 **Issues**: [GitHub Issues](https://github.com/Rahul-Rajpurohitk/S3-like-file-storage-system/issues)
- 💬 **Discussions**: [GitHub Discussions](https://github.com/Rahul-Rajpurohitk/S3-like-file-storage-system/discussions)
- 📚 **Documentation**: [Wiki](https://github.com/Rahul-Rajpurohitk/S3-like-file-storage-system/wiki)


## 🙏 Acknowledgments

- **Spring Boot** - The amazing framework that powers this project
- **PostgreSQL** - Reliable metadata storage
- **Redis** - Fast block-to-replica mapping
- **ZooKeeper** - Distributed coordination
- **Docker** - Easy deployment and development

---

<div align="center">

**Built with ❤️ using Spring Boot, Java 21, and modern distributed systems patterns**

[![Star on GitHub](https://img.shields.io/github/stars/Rahul-Rajpurohitk/S3-like-file-storage-system.svg?style=social&label=Star)](https://github.com/Rahul-Rajpurohitk/S3-like-file-storage-system)
[![Fork on GitHub](https://img.shields.io/github/forks/Rahul-Rajpurohitk/S3-like-file-storage-system.svg?style=social&label=Fork)](https://github.com/Rahul-Rajpurohitk/S3-like-file-storage-system)

</div>
