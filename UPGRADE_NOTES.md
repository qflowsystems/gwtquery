# GWTQuery Upgrade Notes for GWT 2.12.2

This document outlines the changes made to upgrade gwtquery from GWT 2.8.0 to GWT 2.12.2 compatibility.

## Overview

The original gwtquery library (version 1.5-beta1) was incompatible with GWT 2.12.2 due to:
- Removed classes like `DOMImplTrident`
- Changes in GWT's groupId from `com.google.gwt` to `org.gwtproject`
- Migration from old `elemental.json` API to `elemental2` API

## Key Changes Made

### 1. Maven POM Updates

#### Root POM (`pom.xml`)
- **GWT Version**: Updated from `2.8.0` to `2.12.2`
- **GroupId Changes**: Changed GWT dependencies from `com.google.gwt` to `org.gwtproject`
- **Java Version**: Updated compiler plugin to use Java 11
- **Version**: Updated project version to `1.6`

#### Core Module POM (`gwtquery-core/pom.xml`)
- Updated all GWT dependencies to use `org.gwtproject` groupId
- Replaced `gwt-elemental` dependency with:
  - `elemental2-dom`
  - `elemental2-core`
  - `jsinterop-annotations`

### 2. API Migration from elemental.json to elemental2

#### JsonFactoryJre.java
**Before:**
```java
import elemental.json.JsonObject;
import elemental.json.JsonArray;
import elemental.json.JsonFactory;

JsonObject obj = JsonFactory.createObject();
JsonArray arr = JsonFactory.createArray();
```

**After:**
```java
import elemental2.core.JsObject;
import elemental2.core.JsArray;
import jsinterop.base.JsPropertyMap;

JsPropertyMap<Object> obj = JsPropertyMap.of();
JsArray<Object> arr = new JsArray<>();
```

#### JsonBuilderHandler.java
**Key Changes:**
- Replaced `elemental.json.JsonObject` with `jsinterop.base.JsPropertyMap<Object>`
- Replaced `elemental.json.JsonArray` with `elemental2.core.JsArray<Object>`
- Updated property access methods to use elemental2 API
- Created JVM-compatible implementation for testing

### 3. JVM Compatibility for Testing

Created `JreJsPropertyMap.java` to provide JVM-compatible implementation of `JsPropertyMap` for unit tests:

```java
public class JreJsPropertyMap implements JsPropertyMap<Object> {
    private final Map<String, Object> map = new HashMap<>();
    
    // Implements JsPropertyMap interface using HashMap backing
    // Provides JVM-compatible alternative to native JavaScript JsPropertyMap.of()
}
```

### 4. Distribution Management

Added Artifactory deployment configuration to root POM:

```xml
<distributionManagement>
    <repository>
        <id>artifactory-ext-release-local</id>
        <name>Artifactory ext-release-local</name>
        <url>https://qflow.jfrog.io/artifactory/ext-release-local</url>
    </repository>
</distributionManagement>
```

## Build and Test Instructions

### Prerequisites
- Java 11 or higher
- Maven 3.6+
- Access to QFlow Artifactory repository

### Build Commands

1. **Clean and Compile:**
   ```bash
   JAVA_HOME=$(/usr/libexec/java_home -v 11) mvn clean compile -Dcheckstyle.skip=true
   ```

2. **Run Tests:**
   ```bash
   JAVA_HOME=$(/usr/libexec/java_home -v 11) mvn test -Dcheckstyle.skip=true
   ```

3. **Package (Skip Tests):**
   ```bash
   JAVA_HOME=$(/usr/libexec/java_home -v 11) mvn clean package -Dcheckstyle.skip=true -DskipTests=true
   ```

## Publishing to Artifactory

### Method 1: Using Maven Settings File

1. Create a `settings.xml` file in the project root:
   ```xml
   <?xml version="1.0" encoding="UTF-8"?>
   <settings xmlns="http://maven.apache.org/SETTINGS/1.0.0"
             xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
             xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.0.0
                                 http://maven.apache.org/xsd/settings-1.0.0.xsd">
     
     <servers>
       <server>
         <id>artifactory-ext-release-local</id>
         <username>YOUR_USERNAME</username>
         <password>YOUR_PASSWORD</password>
       </server>
     </servers>
     
   </settings>
   ```

2. Deploy using settings file:
   ```bash
   JAVA_HOME=$(/usr/libexec/java_home -v 11) mvn deploy:deploy-file \
     -Dfile=gwtquery-core/target/gwtquery-1.6.jar \
     -DpomFile=gwtquery-core/pom.xml \
     -DrepositoryId=artifactory-ext-release-local \
     -Durl=https://qflow.jfrog.io/artifactory/ext-release-local \
     --settings settings.xml
   ```

### Method 2: Using Command Line Credentials

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 11) mvn deploy:deploy-file \
  -Dfile=gwtquery-core/target/gwtquery-1.6.jar \
  -DpomFile=gwtquery-core/pom.xml \
  -DrepositoryId=artifactory-ext-release-local \
  -Durl=https://qflow.jfrog.io/artifactory/ext-release-local \
  -DrepoUserName=YOUR_USERNAME \
  -DrepoPassword=YOUR_PASSWORD
```

## Integration with QAction Build

To use the upgraded gwtquery in the QAction build:

1. Update the QAction build.gradle to reference the new version:
   ```gradle
   // In build.gradle or dependency configuration
   implementation 'com.googlecode.gwtquery:gwtquery:1.6'
   ```

2. Ensure the QAction build has access to the QFlow Artifactory repository where gwtquery-1.6 is published.

## Known Issues and Limitations

1. **JVM Testing**: Some tests may fail in JVM mode due to native JavaScript dependencies. Use `-DskipTests=true` for deployment builds.

2. **Elemental2 API**: The migration from elemental.json to elemental2 may require additional testing in GWT client-side code.

3. **Backward Compatibility**: This upgrade may not be fully backward compatible with existing GWT 2.8.0 codebases.

## Files Modified

- `pom.xml` - Root POM with GWT 2.12.2 dependencies
- `gwtquery-core/pom.xml` - Core module POM with elemental2 dependencies
- `gwtquery-core/src/main/java/com/google/gwt/query/vm/JsonFactoryJre.java` - API migration
- `gwtquery-core/src/main/java/com/google/gwt/query/vm/JsonBuilderHandler.java` - API migration
- `gwtquery-core/src/main/java/com/google/gwt/query/vm/JreJsPropertyMap.java` - JVM compatibility (new file)

## Version Information

- **Original Version**: gwtquery 1.5-beta1 (GWT 2.8.0)
- **Upgraded Version**: gwtquery 1.6 (GWT 2.12.2)
- **Java Version**: 11
- **Maven Version**: 3.6+ 