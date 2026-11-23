import org.jreleaser.model.Active
import org.jreleaser.model.Signing

plugins {
    id("base")
    id("io.spring.dependency-management") version "1.1.7" apply false
    id("org.jreleaser") version "1.27.0"
}

extra["springBootVersion"] = "4.2.0"
extra["graphqlJavaVersion"] = "26.2"

allprojects {
    group = "dev.clutcher.spring-security"
    version = "1.2.0"
}

subprojects {
    apply(plugin = "java")
    apply(plugin = "io.spring.dependency-management")
    apply(plugin = "maven-publish")

    configure<JavaPluginExtension> {
        toolchain {
            languageVersion = JavaLanguageVersion.of(17)
        }

        withSourcesJar()
        withJavadocJar()
    }

    repositories {
        mavenCentral()
    }

    dependencies {
        "testImplementation"("org.junit.jupiter:junit-jupiter")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    configure<io.spring.gradle.dependencymanagement.dsl.DependencyManagementExtension> {
        imports {
            mavenBom("org.springframework.boot:spring-boot-dependencies:${rootProject.extra["springBootVersion"]}")
        }
    }

    configurePublishing()

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }

    tasks.named<Javadoc>("javadoc") {
        options.encoding = "UTF-8"
        (options as StandardJavadocDocletOptions).addBooleanOption("Xdoclint:all,-missing", true)
    }

    tasks.named<Test>("test") {
        useJUnitPlatform()
    }
}

jreleaser {
    signing {
        pgp {
            active = Active.ALWAYS
            armored = true
            mode = Signing.Mode.COMMAND
        }
    }

    release {
        github {
            repoOwner = "clutcher"
            username = "clutcher"

            changelog {
                formatted = Active.ALWAYS
                preset = "conventional-commits"
            }
        }
    }

    deploy {
        maven {
            mavenCentral {
                register("sonatype") {
                    active = Active.ALWAYS
                    url = "https://central.sonatype.com/api/v1/publisher"
                    stagingRepository(stagingDeployDirectory().path)
                }
            }
        }
    }
}

tasks.named("jreleaserDeploy") {
    dependsOn(subprojects.map { "${it.path}:publish" })
}

tasks.named("jreleaserFullRelease") {
    dependsOn(subprojects.map { "${it.path}:publish" })
}

fun stagingDeployDirectory(): File = rootProject.layout.buildDirectory.dir("staging-deploy").get().asFile

fun Project.configurePublishing() {
    configure<PublishingExtension> {
        publications {
            register<MavenPublication>("default") {
                from(components["java"])

                pom {
                    name = project.name
                    description = provider { project.description }
                    url = "https://github.com/clutcher/spring-security-graphql-requiresscopes"

                    licenses {
                        license {
                            name = "MIT License"
                            url = "https://github.com/clutcher/spring-security-graphql-requiresscopes/blob/main/LICENSE"
                            distribution = "repo"
                        }
                    }

                    developers {
                        developer {
                            id = "clutcher"
                            name = "Igor Zarvanskyi"
                            email = "iclutcher@gmail.com"
                            url = "https://clutcher.dev"
                            organization = "Igor Zarvanskyi"
                            organizationUrl = "https://clutcher.dev"
                        }
                    }

                    scm {
                        connection = "scm:git:git://github.com/clutcher/spring-security-graphql-requiresscopes.git"
                        developerConnection = "scm:git:ssh://github.com/clutcher/spring-security-graphql-requiresscopes.git"
                        url = "https://github.com/clutcher/spring-security-graphql-requiresscopes"
                    }
                }
            }
        }

        repositories {
            maven {
                name = "RootStaging"
                url = uri(stagingDeployDirectory())
            }
        }
    }
}
