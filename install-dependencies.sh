#!/bin/bash

set -e

echo "=========================================="
echo "WMS 系统依赖安装脚本"
echo "=========================================="
echo ""

# 检查是否已安装 Homebrew
if ! command -v brew &> /dev/null; then
    echo "正在安装 Homebrew..."
    /bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"
    
    # 配置 Homebrew 环境变量（Apple Silicon）
    if [[ $(uname -m) == 'arm64' ]]; then
        echo 'eval "$(/opt/homebrew/bin/brew shellenv)"' >> ~/.zprofile
        eval "$(/opt/homebrew/bin/brew shellenv)"
    fi
else
    echo "✓ Homebrew 已安装"
fi

echo ""
echo "正在安装 Java 17..."
brew install openjdk@17

echo ""
echo "正在配置 Java 17..."
sudo ln -sfn /opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk /Library/Java/JavaVirtualMachines/openjdk-17.jdk

# 配置 JAVA_HOME
if [[ $(uname -m) == 'arm64' ]]; then
    echo 'export JAVA_HOME=/opt/homebrew/opt/openjdk@17' >> ~/.zprofile
    echo 'export PATH="$JAVA_HOME/bin:$PATH"' >> ~/.zprofile
    export JAVA_HOME=/opt/homebrew/opt/openjdk@17
    export PATH="$JAVA_HOME/bin:$PATH"
else
    echo 'export JAVA_HOME=/usr/local/opt/openjdk@17' >> ~/.zprofile
    echo 'export PATH="$JAVA_HOME/bin:$PATH"' >> ~/.zprofile
    export JAVA_HOME=/usr/local/opt/openjdk@17
    export PATH="$JAVA_HOME/bin:$PATH"
fi

echo ""
echo "正在安装 Maven..."
brew install maven

echo ""
echo "正在安装 MySQL..."
brew install mysql

echo ""
echo "正在安装 Redis..."
brew install redis

echo ""
echo "正在启动 MySQL..."
brew services start mysql

echo ""
echo "正在启动 Redis..."
brew services start redis

echo ""
echo "等待 MySQL 启动..."
sleep 5

echo ""
echo "正在创建数据库..."
mysql -u root -e "CREATE DATABASE IF NOT EXISTS wms_dev CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

echo ""
echo "正在初始化数据库表..."
mysql -u root wms_dev < /Users/chungang/workspace/wms/sql/V1__init_schema.sql

echo ""
echo "=========================================="
echo "安装完成！"
echo "=========================================="
echo ""
echo "已安装的版本："
java -version
mvn -version
mysql --version
redis-server --version

echo ""
echo "MySQL 和 Redis 已启动"
echo ""
echo "现在可以运行 WMS 系统："
echo "  cd /Users/chungang/workspace/wms/wms-server"
echo "  mvn spring-boot:run"
