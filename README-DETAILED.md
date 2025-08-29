# S3-like Distributed Object Store - Complete Guide

A high-performance, horizontally scalable object storage system built with Java Spring Boot, designed to handle large-scale data storage with enterprise-grade reliability and performance.

## 🎯 Project Overview

This project implements a distributed object storage system similar to Amazon S3, featuring:

- **Scalable Architecture**: Multi-node storage with automatic replication
- **High Availability**: Health-based replica selection and fault tolerance
- **Performance Optimized**: L1 caching, range reads, and parallel processing
- **Production Ready**: Distributed locking, WAL, and garbage collection

## 🏗️ System Architecture

### Component Diagram

```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   File Service  │    │  Storage Node 1 │    │  Storage Node 2 │
│   (API Gateway) │    │                 │    │                 │
│                 │    │  ┌─────────────┐ │    │  ┌─────────────┐ │
│  ┌─────────────┐│    │  │ Block Store │ │    │  │ Block Store │ │
│  │   Cache     ││    │  └─────────────┘ │    │  └─────────────┘ │
│  └─────────────┘│    └─────────────────┘    └─────────────────┘
│                 │
│  ┌─────────────┐│    ┌─────────────────┐    ┌─────────────────┐
│  │ Metadata DB ││    │  Storage Node 3 │    │   ZooKeeper     │
│  └─────────────┘│    │                 │    │                 │
│                 │    │  ┌─────────────┐ │    │  ┌─────────────┐ │
│  ┌─────────────┐│    │  │ Block Store │ │    │  │ Path Locks  │ │
│  │   Redis     ││    │  └─────────────┘ │    │  └─────────────┘ │
│  └─────────────┘│    └─────────────────┘    └─────────────────┘
└─────────────────┘
```

### Data Flow

#### Write Operation
1. **File Upload**: Client uploads file via multipart form
2. **Chunking**: File split into fixed-size blocks (64MB default)
3. **Hashing**: Each block hashed with SHA-256 for deduplication
4. **Replication**: Block replicated to multiple storage nodes
5. **Metadata Update**: File metadata and block locations stored
6. **Commit**: Transaction committed with distributed lock

#### Read Operation
1. **Path Resolution**: File path resolved to block list
2. **Cache Check**: L1 cache checked for each block
3. **Health Selection**: Healthiest replica selected
4. **Block Fetch**: Block retrieved from storage node
5. **Response**: Data streamed back to client

## 🚀 Getting Started

### Prerequisites

- **Java**: Version 21 or higher
- **Docker**: Version 20.10 or higher
- **Docker Compose**: Version 2.0 or higher
- **Maven**: Version 3.6 or higher

### Installation Steps

#### Step 1: Clone and Setup

```bash
# Clone the repository
git clone <repository-url>
cd objstore

# Verify Java version
java -version
```

#### Step 2: Start Infrastructure

```bash
# Start all required services
docker compose up -d

# Verify services are running
docker compose ps
```

Expected output:
```
NAME                COMMAND                  SERVICE             STATUS              PORTS
objstore-postgres-1   "docker-entrypoint.s…"   postgres            running             0.0.0.0:5432->5432/tcp
objstore-redis-1      "docker-entrypoint.s…"   redis               running             0.0.0.0:6379->6379/tcp
objstore-zookeeper-1  "/docker-entrypoint.…"   zookeeper           running             0.0.0.0:2181->2181/tcp
```

#### Step 3: Build Application

```bash
# Clean and build all modules
./mvnw clean package -DskipTests

# Verify build artifacts
ls -la file-service/target/*.jar
ls -la storage-node/target/*.jar
```

#### Step 4: Start Storage Nodes

```bash
# Terminal 1 - Storage Node 1
java -jar storage-node/target/storage-node-0.1.0.jar \
  --server.port=9091 \
  --storage.root=./data/storage1

# Terminal 2 - Storage Node 2  
java -jar storage-node/target/storage-node-0.1.0.jar \
  --server.port=9092 \
  --storage.root=./data/storage2

# Terminal 3 - Storage Node 3
java -jar storage-node/target/storage-node-0.1.0.jar \
  --server.port=9093 \
  --storage.root=./data/storage3
```

#### Step 5: Start File Service

```bash
# Terminal 4 - File Service
java -jar file-service/target/file-service-0.1.0.jar
```

#### Step 6: Verify Installation

```bash
# Test bucket creation
curl -X POST "http://localhost:8080/api/buckets?name=test-bucket"

# Test bucket listing
curl "http://localhost:8080/api/buckets"

# Expected response: [{"name":"test-bucket","createdAt":"..."}]
```

## 📡 API Documentation

### Authentication

Currently, the system runs without authentication for development purposes. In production, implement proper authentication mechanisms.

### Base URL

```
http://localhost:8080/api
```

### Bucket Operations

#### Create Bucket
```http
POST /api/buckets?name={bucket-name}
```

**Example:**
```bash
curl -X POST "http://localhost:8080/api/buckets?name=my-bucket"
```

**Response:** `201 Created`

#### List Buckets
```http
GET /api/buckets
```

**Example:**
```bash
curl "http://localhost:8080/api/buckets"
```

**Response:**
```json
[
  {
    "name": "my-bucket",
    "createdAt": "2024-01-15T10:30:00Z"
  }
]
```

#### Delete Bucket
```http
DELETE /api/buckets?name={bucket-name}
```

**Note:** Bucket must be empty to delete.

### Directory Operations

#### Create Directory
```http
POST /api/directories?bucket={bucket}&path={directory-path}
```

**Example:**
```bash
curl -X POST "http://localhost:8080/api/directories?bucket=my-bucket&path=/documents/"
```

#### List Directory Contents
```http
GET /api/directories?bucket={bucket}&path={directory-path}
```

**Example:**
```bash
curl "http://localhost:8080/api/directories?bucket=my-bucket&path=/documents/"
```

**Response:**
```json
[
  {
    "name": "file1.txt",
    "path": "/my-bucket/documents/file1.txt",
    "type": "FILE",
    "sizeBytes": 1024,
    "createdAt": "2024-01-15T10:30:00Z"
  }
]
```

### File Operations

#### Upload File
```http
POST /api/files?bucket={bucket}&key={file-path}
Content-Type: multipart/form-data
```

**Example:**
```bash
curl -X POST "http://localhost:8080/api/files?bucket=my-bucket&key=/documents/file.txt" \
  -F "file=@/path/to/local/file.txt"
```

#### Download File
```http
GET /api/files?bucket={bucket}&key={file-path}
```

**Example:**
```bash
curl "http://localhost:8080/api/files?bucket=my-bucket&key=/documents/file.txt" \
  -o downloaded-file.txt
```

#### Download with Range
```http
GET /api/files?bucket={bucket}&key={file-path}
Range: bytes={start}-{end}
```

**Example:**
```bash
curl -H "Range: bytes=0-1023" \
  "http://localhost:8080/api/files?bucket=my-bucket&key=/documents/file.txt"
```

**Response:** `206 Partial Content` with `Content-Range` header

#### Delete File
```http
DELETE /api/files?bucket={bucket}&key={file-path}
```

**Example:**
```bash
curl -X DELETE "http://localhost:8080/api/files?bucket=my-bucket&key=/documents/file.txt"
```

## ⚙️ Configuration

### File Service Configuration

Location: `file-service/src/main/resources/application.yml`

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
    factor: 3             # Number of replicas per block
    quorum: 2             # Minimum replicas for write success
  cache:
    blocks:
      maxEntries: 1000    # Maximum cache entries
      expireAfterAccess: 300s  # Cache TTL
  storageNodes:
    - "http://localhost:9091"
    - "http://localhost:9092"
    - "http://localhost:9093"

logging:
  level:
    com.example.objstore: INFO
```

### Storage Node Configuration

Location: `storage-node/src/main/resources/application.yml`

```yaml
server:
  port: 9091

storage:
  root: ./data/storage1

logging:
  level:
    com.example.objstore: INFO
```

### Environment Variables

You can override configuration using environment variables:

```bash
# File Service
export OBJSTORE_CHUNK_SIZE_BYTES=33554432  # 32MB blocks
export OBJSTORE_REPLICATION_FACTOR=5
export OBJSTORE_REPLICATION_QUORUM=3

# Storage Node
export SERVER_PORT=9091
export STORAGE_ROOT=./data/storage1
```

## 🔧 Development Guide

### Project Structure

```
objstore/
├── file-service/                    # Main API service
│   ├── src/main/java/
│   │   └── com/example/objstore/fileservice/
│   │       ├── config/             # Configuration classes
│   │       ├── entity/             # JPA entities
│   │       ├── kv/                 # Key-value operations
│   │       ├── lock/               # Distributed locking
│   │       ├── net/                # Network clients
│   │       ├── repo/               # Repository interfaces
│   │       ├── service/            # Business logic
│   │       ├── util/               # Utility classes
│   │       └── web/                # REST controllers
│   └── src/main/resources/
│       ├── application.yml         # Configuration
│       └── schema.sql              # Database schema
├── storage-node/                    # Block storage service
│   ├── src/main/java/
│   │   └── com/example/objstore/storagenode/
│   │       └── web/                # Block API endpoints
│   └── src/main/resources/
│       └── application.yml         # Configuration
├── docker-compose.yml              # Infrastructure setup
├── pom.xml                         # Parent POM
└── README.md                       # This file
```

### Running in IDE

#### IntelliJ IDEA

1. **Import Project**: Open as Maven project
2. **Start Infrastructure**: Run `docker compose up -d`
3. **Run Storage Nodes**: 
   - Run `StorageNodeApp` with VM options: `--server.port=9091 --storage.root=./data/storage1`
   - Repeat for ports 9092, 9093
4. **Run File Service**: Run `ObjstoreFileServiceApp`

#### Eclipse

1. **Import Project**: Import as Maven project
2. **Configure Run Configurations**: Similar to IntelliJ setup
3. **Start Services**: Follow same steps as above

### Testing

#### Unit Tests

```bash
# Run all tests
./mvnw test

# Run specific module tests
./mvnw test -pl file-service
./mvnw test -pl storage-node
```

#### Integration Tests

```bash
# Start infrastructure
docker compose up -d

# Run integration tests
./mvnw verify
```

#### Manual Testing

```bash
# Test file upload
curl -X POST "http://localhost:8080/api/files?bucket=test&key=/test.txt" \
  -F "file=@/tmp/test.txt"

# Test file download
curl "http://localhost:8080/api/files?bucket=test&key=/test.txt"

# Test range read
curl -H "Range: bytes=0-1023" \
  "http://localhost:8080/api/files?bucket=test&key=/test.txt"
```

## 📊 Performance Tuning

### Block Size Optimization

**Smaller Blocks (16-32MB)**
- ✅ Faster uploads for small files
- ✅ Better parallelization
- ✅ Lower memory usage
- ❌ More metadata overhead
- ❌ More network requests

**Larger Blocks (64-128MB)**
- ✅ Better compression ratios
- ✅ Fewer metadata operations
- ✅ Better for large files
- ❌ Higher memory usage
- ❌ Slower uploads for small files

### Replication Configuration

**High Availability (5 replicas, quorum 3)**
```yaml
objstore:
  replication:
    factor: 5
    quorum: 3
```

**Balanced (3 replicas, quorum 2)**
```yaml
objstore:
  replication:
    factor: 3
    quorum: 2
```

**Cost Optimized (2 replicas, quorum 1)**
```yaml
objstore:
  replication:
    factor: 2
    quorum: 1
```

### Cache Configuration

**High Performance**
```yaml
objstore:
  cache:
    blocks:
      maxEntries: 10000
      expireAfterAccess: 600s
```

**Memory Efficient**
```yaml
objstore:
  cache:
    blocks:
      maxEntries: 100
      expireAfterAccess: 60s
```

## 🔍 Monitoring and Debugging

### Health Checks

```bash
# File Service Health
curl "http://localhost:8080/actuator/health"

# Storage Node Health
curl "http://localhost:9091/actuator/health"
curl "http://localhost:9092/actuator/health"
curl "http://localhost:9093/actuator/health"
```

### Logs

```bash
# File Service Logs
tail -f logs/file-service.log

# Storage Node Logs
tail -f logs/storage-node-9091.log
tail -f logs/storage-node-9092.log
tail -f logs/storage-node-9093.log
```

### Metrics

The system exposes metrics via Spring Boot Actuator:

```bash
# Metrics endpoint
curl "http://localhost:8080/actuator/metrics"

# Specific metrics
curl "http://localhost:8080/actuator/metrics/jvm.memory.used"
curl "http://localhost:8080/actuator/metrics/process.cpu.usage"
```

## 🚨 Troubleshooting

### Common Issues

#### 1. Port Already in Use

**Error:** `Port 8080 is already in use`

**Solution:**
```bash
# Find process using port
lsof -i :8080

# Kill process
kill -9 <PID>

# Or change port in application.yml
server:
  port: 8081
```

#### 2. Database Connection Failed

**Error:** `Connection to PostgreSQL failed`

**Solution:**
```bash
# Check if PostgreSQL is running
docker compose ps postgres

# Restart PostgreSQL
docker compose restart postgres

# Check logs
docker compose logs postgres
```

#### 3. Storage Node Unreachable

**Error:** `No healthy replicas for block`

**Solution:**
```bash
# Check storage node health
curl "http://localhost:9091/actuator/health"

# Restart storage node
# Check disk space
df -h

# Check storage directory permissions
ls -la ./data/storage1/
```

#### 4. High Memory Usage

**Symptoms:** Slow performance, OOM errors

**Solutions:**
```yaml
# Reduce cache size
objstore:
  cache:
    blocks:
      maxEntries: 500

# Increase JVM heap
java -Xmx2g -jar file-service/target/file-service-0.1.0.jar
```

### Debug Mode

Enable debug logging:

```yaml
logging:
  level:
    com.example.objstore: DEBUG
    org.springframework.web: DEBUG
```

## 🔮 Future Enhancements

### Planned Features

1. **Authentication & Authorization**
   - JWT-based authentication
   - Role-based access control
   - S3-compatible signatures

2. **Advanced Storage Features**
   - Erasure coding for data protection
   - Tiered storage (hot/cold)
   - Data compression

3. **Performance Improvements**
   - Range prefetching for streaming
   - Multi-part upload support
   - Background replication

4. **Monitoring & Observability**
   - Prometheus metrics
   - Grafana dashboards
   - Distributed tracing

5. **Scalability Enhancements**
   - Service discovery integration
   - Load balancing
   - Multi-region support

### Contributing

1. **Fork** the repository
2. **Create** a feature branch (`git checkout -b feature/amazing-feature`)
3. **Commit** your changes (`git commit -m 'Add amazing feature'`)
4. **Push** to the branch (`git push origin feature/amazing-feature`)
5. **Open** a Pull Request

### Code Style

- Follow Java coding conventions
- Use meaningful variable and method names
- Add comprehensive unit tests
- Include JavaDoc for public APIs

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🤝 Support

- **Issues**: Report bugs and feature requests via GitHub Issues
- **Discussions**: Join community discussions on GitHub Discussions
- **Documentation**: Check the [Wiki](https://github.com/your-repo/wiki) for detailed guides

---

**Built with ❤️ using Spring Boot, Java 21, and modern distributed systems patterns.**
