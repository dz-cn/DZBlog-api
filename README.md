# 技途手记项目说明
技途手记是基于 Spring Boot 构建的博客平台，核心启动与运行相关信息如下：

## 核心启动方式
   ### 基础启动：
   基于 Spring Boot 框架，可通过 main 方法直接启动项目主类（如 BlogApplication），也可通过 mvn spring-boot:run 命令启动；
   ### 依赖环境：
   运行前需确保 Redis、Kafka、Elasticsearch、RabbitMQ 等中间件已部署并配置正确，本地 Ollama 模型需提前启动。
