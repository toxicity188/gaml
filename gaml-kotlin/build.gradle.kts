import com.vanniktech.maven.publish.JavaLibrary
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar

plugins {
    `java-library`
    kotlin("jvm")
    id("org.jetbrains.dokka") version "2.3.0"
    id("com.vanniktech.maven.publish")
}

group = rootProject.group
version = rootProject.version
repositories { mavenCentral() }
kotlin {
    jvmToolchain(17)
    compilerOptions.javaParameters.set(true)
}
dependencies {
    api(project(":"))
    implementation(kotlin("reflect"))
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
tasks.test { useJUnitPlatform() }
tasks.withType<Jar>().configureEach {
    from(rootProject.file("LICENSE.md")) { into("META-INF") }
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
    configure(JavaLibrary(JavadocJar.Dokka(tasks.named("dokkaGeneratePublicationHtml")), SourcesJar.Sources()))

    pom {
        name.set("gaml-kotlin")
        description.set("Kotlin extensions and constructor binding for gaml.")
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

