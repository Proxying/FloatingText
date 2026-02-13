plugins {
    java
    idea
    `maven-publish`
}

group = "dev.proxying"
version = "1.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
    mavenLocal()
    maven("https://maven.hytale.com/release") { name = "hytale-release" }
    maven("https://maven.hytale.com/pre-release") { name = "hytale-pre-release" }
}

val lombokVersion = "1.18.42"

dependencies {
    compileOnly("com.hypixel.hytale:Server:+")
    compileOnly("org.projectlombok:lombok:$lombokVersion")
    annotationProcessor("org.projectlombok:lombok:$lombokVersion")
    compileOnly("javax.annotation:javax.annotation-api:1.3.2")
}

tasks.processResources {
    filesMatching("**/*.json") {
        expand(
            "version" to project.version,
            "name" to project.name,
            "group" to project.group
        )
    }
    exclude("**/*.jar")
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifactId = "floatingtext"
        }
    }
}

idea {
    module {
        isDownloadSources = true
        isDownloadJavadoc = true
    }
}
