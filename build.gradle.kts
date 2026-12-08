plugins {
    `java-library`
}

group = "io.github.toxicity188.gaml"
version = "1.0.0"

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
    options.release.set(17)
    options.compilerArgs.add("-parameters")
}

tasks.javadoc {
    exclude("**/internal/**")
}
