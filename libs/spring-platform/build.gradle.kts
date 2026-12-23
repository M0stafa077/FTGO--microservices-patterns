import net.ltgt.gradle.errorprone.CheckSeverity
import net.ltgt.gradle.errorprone.errorprone
import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    `java-library`
    id("org.springframework.boot") version "4.2.0" apply false
    id("io.spring.dependency-management") version "1.1.7"
    id("com.diffplug.spotless") version "8.12.0"
    id("net.ltgt.errorprone") version "5.2.0"
}

group = "com.ftgo"
version = "0.0.1-SNAPSHOT"
description = "Shared code of the FTGO Spring Boot services"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencyManagement {
    imports {
        mavenBom(SpringBootPlugin.BOM_COORDINATES)
    }
}

dependencies {
    api("org.springframework.boot:spring-boot-starter-actuator")
    api("org.springframework.boot:spring-boot-starter-jdbc")
    api("org.springframework.boot:spring-boot-starter-kafka")
    api("org.springframework.boot:spring-boot-starter-opentelemetry")
    api("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    api("org.springframework.boot:spring-boot-starter-validation")
    api("org.springframework.boot:spring-boot-starter-webmvc")
    api("org.jspecify:jspecify")
    implementation("net.ttddyy.observation:datasource-micrometer-spring-boot:2.3.1")
    implementation("com.networknt:json-schema-validator:3.0.9")
    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")
    errorprone("com.google.errorprone:error_prone_core:2.53.0")
    errorprone("com.uber.nullaway:nullaway:0.14.4")
}

tasks.processResources {
    from("../contracts/json-schema") {
        into("contracts")
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("-parameters", "-Xlint:all,-processing,-serial", "-Werror"))
    options.errorprone {
        disableWarningsInGeneratedCode = true
        check("NullAway", CheckSeverity.ERROR)
        option("NullAway:AnnotatedPackages", "com.ftgo")
        option("NullAway:JSpecifyMode", "true")
    }
}

spotless {
    java {
        removeUnusedImports()
        formatAnnotations()
        prettier(mapOf("prettier" to "3.9.10", "prettier-plugin-java" to "2.12.0"))
            .config(
                mapOf(
                    "parser" to "java",
                    "plugins" to listOf("prettier-plugin-java"),
                    "printWidth" to 100,
                ),
            )
    }
}
