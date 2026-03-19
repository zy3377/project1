#!/bin/bash

echo "========================================="
echo "企业文档管理系统 - 测试脚本"
echo "========================================="
echo ""

echo "步骤1：检查依赖服务"
echo "========================================="

# 检查 PostgreSQL
if docker ps | grep -q postgres; then
    echo "✅ PostgreSQL 已启动"
else
    echo "❌ PostgreSQL 未启动"
    echo "启动命令：docker run -d --name postgres -e POSTGRES_DB=document_db -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -p 5432:5432 postgres:15"
fi

# 检查 RabbitMQ
if docker ps | grep -q rabbitmq; then
    echo "✅ RabbitMQ 已启动"
else
    echo "❌ RabbitMQ 未启动"
    echo "启动命令：docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management"
fi

# 检查 Redis
if docker ps | grep -q redis; then
    echo "✅ Redis 已启动"
else
    echo "❌ Redis 未启动"
    echo "启动命令：docker run -d --name redis -p 6379:6379 redis:7"
fi

# 检查 MinIO
if docker ps | grep -q minio; then
    echo "✅ MinIO 已启动"
else
    echo "❌ MinIO 未启动"
    echo "启动命令：docker run -d --name minio -e MINIO_ROOT_USER=minioadmin -e MINIO_ROOT_PASSWORD=minioadmin -p 9000:9000 -p 9001:9001 minio/minio server /data --console-address \":9001""
fi

echo ""
echo "步骤2：初始化数据库"
echo "========================================="
echo "执行命令：psql -h localhost -U postgres -d document_db -f src/main/resources/sql/schema.sql"
echo ""

echo "步骤3：创建测试文档"
echo "========================================="
echo "创建 Spring Boot 部署文档..."
cat > spring-boot-deploy.txt << 'EOF'
Spring Boot 部署指南

1. 准备环境
   - 安装 JDK 11+
   - 安装 Maven

2. 打包应用
   mvn clean package

3. 运行应用
   java -jar app.jar

4. 配置数据库
   spring.datasource.url=jdbc:postgresql://localhost:5432/mydb
   spring.datasource.username=postgres
   spring.datasource.password=postgres

5. 启动应用
   ./mvnw spring-boot:run
EOF

echo "✅ 测试文档已创建：spring-boot-deploy.txt"
echo ""

echo "步骤4：测试文档上传"
echo "========================================="
echo "创建文档..."
curl -X POST "http://localhost:8123/api/doc/documents" \
  -F "title=Spring Boot部署指南" \
  -F "description=详细的Spring Boot部署步骤"

echo ""
echo "上传文档版本（假设 documentId=1）..."
curl -X POST "http://localhost:8123/api/doc/documents/1/versions" \
  -F "file=@spring-boot-deploy.txt"

echo ""
echo "步骤5：测试文档搜索"
echo "========================================="
echo "测试文档助手..."
curl "http://localhost:8123/api/ai/document/chat/sse?message=帮我找一下关于Spring Boot部署的文档&chatId=test123"

echo ""
echo "步骤6：检查日志"
echo "========================================="
echo "查看应用日志，检查："
echo "1. PostgreSQL 连接是否成功"
echo "2. RabbitMQ 连接是否成功"
echo "3. PgVector 初始化是否成功"
echo "4. RabbitMQ 消费者是否启动"
echo "5. 文档上传是否成功"
echo "6. 向量化是否成功"

echo ""
echo "========================================="
echo "测试完成！"
echo "========================================="
