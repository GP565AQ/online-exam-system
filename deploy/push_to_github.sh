#!/bin/bash
# -*- coding: utf-8 -*-
# 推送本地仓库到 GitHub（在有凭据的机器上执行）
# 用法：
#   方式1（HTTPS + PAT）：GITHUB_TOKEN=你的token bash push_to_github.sh
#   方式2（已配置 SSH key）：bash push_to_github.sh ssh
set -e
cd "$(dirname "$0")/.."
REPO_NAME="online-exam-system"
USER="GP565AQ"

if [ "$1" = "ssh" ]; then
  REMOTE="git@github.com:${USER}/${REPO_NAME}.git"
else
  if [ -z "$GITHUB_TOKEN" ]; then
    echo "错误：请设置 GITHUB_TOKEN 环境变量（Personal Access Token，需 repo 权限）"
    echo "用法：GITHUB_TOKEN=xxx bash $0"
    exit 1
  fi
  REMOTE="https://${GITHUB_TOKEN}@github.com/${USER}/${REPO_NAME}.git"
fi

echo "目标仓库: https://github.com/${USER}/${REPO_NAME}"
if git remote get-url origin >/dev/null 2>&1; then
  git remote set-url origin "$REMOTE"
else
  git remote add origin "$REMOTE"
fi
echo "推送中..."
git push -u origin main
echo "完成: https://github.com/${USER}/${REPO_NAME}"
