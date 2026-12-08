import com.vanniktech.maven.publish.JavaLibrary
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar
import org.gradle.api.attributes.java.TargetJvmEnvironment
import org.gradle.api.attributes.Bundling
import org.gradle.jvm.tasks.Jar

plugins {
    kotlin("jvm") version "2.5.0" apply false
    `java-library`
    id("com.gradleup.shadow") version "9.6.1"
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

val embedded = configurations.create("embedded") {
    isCanBeConsumed = false
}

configurations.compileClasspath {
    extendsFrom(embedded)
}

configurations.testImplementation {
    extendsFrom(embedded)
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))

    add(embedded.name, "org.snakeyaml:snakeyaml-engine:3.2")
    add(embedded.name, "io.leangen.geantyref:geantyref:2.0.1")
    compileOnlyApi("org.jetbrains:annotations:26.1.0")

    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

shadow {
    addShadowVariantIntoJavaComponent.set(false)
}

tasks.jar {
    enabled = false
}

tasks.shadowJar {
    archiveClassifier.set("")
    configurations.set(listOf(embedded))
    relocate("org.snakeyaml.engine.v2", "io.github.toxicity188.gaml.internal.snakeyaml")
    relocate("org.snakeyaml.engine.external", "io.github.toxicity188.gaml.internal.snakeyaml.external")
    relocate("io.leangen.geantyref", "io.github.toxicity188.gaml.internal.geantyref")
    from("licenses") {
        into("META-INF/licenses")
    }
}

// Keep the Java component's API and runtime metadata while replacing its binary.
listOf(configurations.apiElements, configurations.runtimeElements).forEach { elements ->
    elements.configure {
        attributes.attribute(TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE, objects.named(TargetJvmEnvironment.STANDARD_JVM))
        attributes.attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.SHADOWED))
        outgoing.artifacts.clear()
        outgoing.artifact(tasks.shadowJar)
    }
}

tasks.test {
    useJUnitPlatform()
    inputs.file("README.md").withPathSensitivity(PathSensitivity.RELATIVE)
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
