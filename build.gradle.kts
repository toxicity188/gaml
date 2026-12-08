import com.vanniktech.maven.publish.JavaLibrary
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar
import org.gradle.jvm.tasks.Jar

plugins {
    `java-library`
    id("com.vanniktech.maven.publish") version "0.37.0"
    id("dev.yumi.gradle.licenser") version "4.0.0"
}

group = "io.github.toxicity188.gaml"
version = providers.gradleProperty("project_version").get()

repositories {
    mavenCentral()
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(17))
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))

    implementation("org.snakeyaml:snakeyaml-engine:3.2")
    implementation("io.leangen.geantyref:geantyref:2.0.1")
    compileOnlyApi("org.jetbrains:annotations:26.1.0")

    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(17)
    options.compilerArgs.add("-parameters")
}

tasks.javadoc {
    exclude("**/internal/**")
}

license {
    rule(file("LICENSE_HEADER"))
    include("**/*.java")
}

tasks.withType<Jar>().configureEach {
    from(rootProject.file("LICENSE.md")) {
        into("META-INF")
    }
}

publishing {
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/toxicity188/gaml")
            credentials {
                username = providers.environmentVariable("GITHUB_ACTOR").orNull
                password = providers.environmentVariable("PACKAGES_API_TOKEN").orNull
            }
        }
    }
}

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()
    configure(JavaLibrary(JavadocJar.Javadoc(), SourcesJar.Sources()))

    pom {
        name.set("gaml")
        description.set("A JVM library for YAML data binding and comment-aware configuration management.")
        inceptionYear.set("2026")
        url.set("https://github.com/toxicity188/gaml")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/license/mit")
            }
        }
        developers {
            developer {
                id.set("toxicity188")
                name.set("toxicity188")
                url.set("https://github.com/toxicity188")
            }
        }
        scm {
            url.set("https://github.com/toxicity188/gaml")
            connection.set("scm:git:https://github.com/toxicity188/gaml.git")
            developerConnection.set("scm:git:ssh://git@github.com/toxicity188/gaml.git")
        }
    }
}
