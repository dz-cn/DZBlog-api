FROM openjdk:17-jdk-slim

ENV TZ=Asia/Shanghai

COPY ./target/DZBlog-api-1.0-SNAPSHOT.jar /app.jar

# 全部完成后，开启，表明只使用 JIT编译器，增加运行速度，但是启动速度慢10倍
ENTRYPOINT ["java","-Xcomp","-jar","/app.jar"]

ENTRYPOINT ["java","-jar","/app.jar"]