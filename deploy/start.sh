#!/bin/bash
# 一键启动脚本
echo "=========================================="
echo "  在线考试系统 - 一键启动"
echo "=========================================="
cd "$(dirname "$0")"
docker-compose up -d
echo ""
echo "等待服务启动..."
sleep 30
echo ""
echo "服务地址："
echo "  前端页面:     http://localhost"
echo "  后端 API:     http://localhost:8080"
echo "  API 文档:     http://localhost:8080/doc.html"
echo "  MinIO 控制台: http://localhost:9001 (minioadmin/minioadmin)"
echo ""
echo "演示账号: admin / teacher / student，密码均为 123456"
