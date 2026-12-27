plugins {
    id("com.vanniktech.maven.publish")
}

mavenPublishing {
    pom {
        name.set("Dowel Server")
        description.set("What a Spring server marks its code with for Dowel's TypeScript client generator.")
    }
}
