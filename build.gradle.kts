import com.diffplug.gradle.spotless.SpotlessExtension
import com.vanniktech.maven.publish.MavenPublishBaseExtension

plugins {
    id("com.diffplug.spotless") version "8.12.0" apply false
    id("com.vanniktech.maven.publish") version "0.37.0" apply false
}

allprojects {
    group = "dev.liamnet"

    repositories {
        mavenCentral()
    }
}

subprojects {
    apply(plugin = "java-library")
    apply(plugin = "checkstyle")
    apply(plugin = "pmd")
    apply(plugin = "com.diffplug.spotless")

    the<JavaPluginExtension>().toolchain.languageVersion.set(JavaLanguageVersion.of(25))

    tasks.withType<JavaCompile>().configureEach {
        options.release.set(21)
        options.compilerArgs.add("-parameters")
    }

    the<CheckstyleExtension>().apply {
        toolVersion = "14.5.0"
        configFile = rootProject.file("config/checkstyle/checkstyle.xml")
    }

    the<PmdExtension>().apply {
        toolVersion = "7.30.0"
        isConsoleOutput = true
        ruleSetFiles = files(rootProject.file("config/pmd/pmd-ruleset.xml"))
        ruleSets = emptyList()
    }

    // Test sources use a ruleset that relaxes rules which misfire on tests; main keeps all rules.
    tasks.named<Pmd>("pmdTest") {
        ruleSetFiles = rootProject.files("config/pmd/pmd-test-ruleset.xml")
    }

    the<SpotlessExtension>().java {
        palantirJavaFormat("2.103.0")
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }

    tasks.register("lint") {
        dependsOn("spotlessCheck", "checkstyleMain", "pmdMain")
    }

    dependencies {
        "testImplementation"(platform("org.junit:junit-bom:6.1.3"))
        "testImplementation"("org.junit.jupiter:junit-jupiter")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }

    tasks.withType<Javadoc>().configureEach {
        (options as StandardJavadocDocletOptions).addStringOption("Xdoclint:all,-missing", "-quiet")
    }

    plugins.withId("com.vanniktech.maven.publish") {
        configure<MavenPublishBaseExtension> {
            publishToMavenCentral()
            if (providers.gradleProperty("signingInMemoryKey").isPresent) {
                signAllPublications()
            }

            pom {
                url.set("https://github.com/LiamDev06/dowel")
                inceptionYear.set("2026")
                licenses {
                    license {
                        name.set("Apache-2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        distribution.set("repo")
                    }
                }
                developers {
                    developer {
                        id.set("LiamDev06")
                        name.set("Liam Hillefors")
                        url.set("https://github.com/LiamDev06")
                    }
                }
                scm {
                    url.set("https://github.com/LiamDev06/dowel")
                    connection.set("scm:git:git://github.com/LiamDev06/dowel.git")
                    developerConnection.set("scm:git:ssh://git@github.com/LiamDev06/dowel.git")
                }
            }
        }
    }
}
