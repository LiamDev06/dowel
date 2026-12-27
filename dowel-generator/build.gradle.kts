plugins {
    id("com.vanniktech.maven.publish")
}

dependencies {
    implementation(platform("org.springframework.boot:spring-boot-dependencies:4.2.1"))
    implementation(project(":dowel-server"))

    implementation("org.springframework:spring-context")
    implementation("org.springframework:spring-web")
    implementation("io.projectreactor:reactor-core")
    implementation("com.fasterxml.jackson.core:jackson-databind")

    testImplementation("org.checkerframework:checker-qual:4.5.0")
    testCompileOnly(platform("org.springframework.boot:spring-boot-dependencies:4.2.1"))
    testCompileOnly("org.projectlombok:lombok")
    testAnnotationProcessor(platform("org.springframework.boot:spring-boot-dependencies:4.2.1"))
    testAnnotationProcessor("org.projectlombok:lombok")
}

mavenPublishing {
    pom {
        name.set("Dowel Generator")
        description.set("Generates a typed TypeScript client from the controllers of a Spring server.")
    }
}
