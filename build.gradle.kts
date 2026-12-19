plugins {
    java
}
group = "com.mahin"
version = "1.0.0"
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(8)
    }
}
repositories {
    maven("https://repo.aikar.co/nexus/content/repositories/aikar/")
}
dependencies {
    compileOnly("org.github.paperspigot:paperspigot-api:1.8.8-R0.1-SNAPSHOT")
}
