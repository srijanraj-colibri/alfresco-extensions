
FROM maven:3.9.9-eclipse-temurin-17 AS builder

WORKDIR /build

# Copy both extensions into build context
COPY upload-events-extension /build/upload-events-extension
COPY zip-extraction-extension /build/zip-extraction-extension

# Build upload-events-extension
WORKDIR /build/upload-events-extension
RUN mvn clean package -DskipTests

# Build zip-extraction-extension
WORKDIR /build/zip-extraction-extension
RUN mvn clean package -DskipTests
    
    
FROM alfresco/alfresco-content-repository-community:25.3.0

# Copy upload-events-extension JAR
COPY --from=builder \
    /build/upload-events-extension/target/upload-events-extension-1.0.0.jar \
    /usr/local/tomcat/webapps/alfresco/WEB-INF/lib/

# Copy zip-extraction-extension JAR
COPY --from=builder \
    /build/zip-extraction-extension/target/zip-extraction-extension-1.0.0.jar \
    /usr/local/tomcat/webapps/alfresco/WEB-INF/lib/
    