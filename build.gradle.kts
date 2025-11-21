plugins {
    java
}

group = "com.github.meiiraru"
version = "1.0.0"
val mainClass = "zmap.ZMapParser"

repositories {
    mavenCentral()
}

dependencies {

}

tasks.register<Jar>("fatJar") {
    //archiveClassifier.set(os)
    duplicatesStrategy = DuplicatesStrategy.INCLUDE

    manifest.attributes["Main-Class"] = mainClass

    from(sourceSets.main.get().output)
    from(configurations.runtimeClasspath.get().map { if (it.isDirectory) it else zipTree(it) })
}

tasks.jar {
    archiveClassifier.set("")
    manifest.attributes["Main-Class"] = mainClass
    from("LICENSE.md")
}