#!/bin/sh
# Maven Wrapper 启动脚本
BASE_DIR=$(cd "$(dirname "$0")" && pwd)
JAVA_HOME=${JAVA_HOME:-$(dirname $(dirname $(readlink -f $(which java))))}
MAVEN_HOME="$BASE_DIR/.mvn/wrapper/apache-maven-3.9.6"
if [ ! -d "$MAVEN_HOME" ]; then
  echo "正在下载 Maven 3.9.6..."
  curl -sL -o "$BASE_DIR/.mvn/wrapper/maven.zip" "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.6/apache-maven-3.9.6-bin.zip"
  unzip -q "$BASE_DIR/.mvn/wrapper/maven.zip" -d "$BASE_DIR/.mvn/wrapper/"
fi
"$MAVEN_HOME/bin/mvn" "$@"
