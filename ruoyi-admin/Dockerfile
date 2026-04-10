FROM image.onecode.cmict.cloud/library/amazoncorretto-x86:java17
#RUN adduser -d /app -s /bin/bash app
#USER app
#ENV TZ=Asia/Shanghai
WORKDIR /app
COPY target/*.jar metric-light-server.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar","-XX:InitialRAMPercentage=75.0","-XX:MaxRAMPercentage=75.0","-XX:+UseG1GC","-XX:+UseFastAccessorMethods","-XX:+UseStringDeduplication","-XX:+UseCompressedOops","-XX:+OptimizeStringConcat","/app/metric-light-server.jar"]
