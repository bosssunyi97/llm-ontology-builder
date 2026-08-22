FROM image.onecode.cmict.cloud/library/java:21
#RUN adduser -d /app -s /bin/bash app
#USER app
#ENV TZ=Asia/Shanghai
WORKDIR /app
RUN apt-get update \
    && apt-get install -y --no-install-recommends fontconfig fonts-dejavu-core \
    && fc-cache -f \
    && rm -rf /var/lib/apt/lists/*
ENV JAVA_TOOL_OPTIONS="-Djava.awt.headless=true"
COPY target/ruoyi-admin.jar metric-light-server.jar
EXPOSE 8080
ENTRYPOINT ["java","-Djava.awt.headless=true","-XX:InitialRAMPercentage=75.0","-XX:MaxRAMPercentage=75.0","-XX:+UseG1GC","-XX:+UseStringDeduplication","-XX:+UseCompressedOops","-XX:+OptimizeStringConcat","-jar","/app/metric-light-server.jar"]
