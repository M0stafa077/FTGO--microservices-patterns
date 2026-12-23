import net.ltgt.gradle.errorprone.CheckSeverity
import net.ltgt.gradle.errorprone.errorprone

plugins {
    java
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
    id("org.jooq.jooq-codegen-gradle") version "3.21.9"
    id("com.diffplug.spotless") version "8.12.0"
    id("net.ltgt.errorprone") version "5.2.0"
}

group = "com.ftgo"
version = "0.0.1-SNAPSHOT"
description = "FTGO Accounting Service"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.ftgo:spring-platform")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-jooq")
    implementation("org.flywaydb:flyway-database-postgresql")
    compileOnly("org.projectlombok:lombok")
    runtimeOnly("org.postgresql:postgresql")
    annotationProcessor("org.projectlombok:lombok")
    jooqCodegen("org.jooq:jooq-meta-extensions")
    errorprone("com.google.errorprone:error_prone_core:2.53.0")
    errorprone("com.uber.nullaway:nullaway:0.14.4")
}

val generatedPackage = "com.ftgo.accountingservice.account.eventstore.generated"

// DDLDatabase runs the migration files in memory, so the build needs no running Postgres.
jooq {
    configuration {
        generator {
            database {
                name = "org.jooq.meta.extensions.ddl.DDLDatabase"
                inputSchema = "public"
                includes = "account_events"
                forcedTypes {
                    forcedType {
                        name = "JSONB"
                        includeExpression = ".*\\.payload"
                    }
                }
                properties {
                    property {
                        key = "scripts"
                        value = "src/main/resources/db/migration/*.sql"
                    }
                    property {
                        key = "sort"
                        value = "flyway"
                    }
                    property {
                        key = "defaultNameCase"
                        value = "lower"
                    }
                    property {
                        key = "parseIgnoreComments"
                        value = "true"
                    }
                }
            }
            target {
                packageName = generatedPackage
            }
        }
    }
}

tasks.jooqCodegen {
    inputs.dir("src/main/resources/db/migration")
}

tasks.compileJava {
    dependsOn(tasks.jooqCodegen)
}

tasks.check {
    dependsOn(gradle.includedBuild("spring-platform").task(":check"))
}

tasks.spotlessApply {
    dependsOn(gradle.includedBuild("spring-platform").task(":spotlessApply"))
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("-Xlint:all,-processing,-serial", "-Werror"))
    options.errorprone {
        disableWarningsInGeneratedCode = true
        excludedPaths = ".*/build/generated-sources/.*"
        check("NullAway", CheckSeverity.ERROR)
        option("NullAway:AnnotatedPackages", "com.ftgo")
        option("NullAway:UnannotatedSubPackages", generatedPackage)
        option("NullAway:JSpecifyMode", "true")
    }
}

spotless {
    java {
        targetExclude("build/**")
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
