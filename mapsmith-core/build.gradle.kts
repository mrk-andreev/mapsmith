import java.math.BigDecimal
import java.util.concurrent.TimeUnit
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification

plugins {
  `java-library`
  alias(libs.plugins.maven.publish)
}

// Templates are ordinary Java checked by javac; the annotation processor stamps out one class per
// primitive type pair into the annotation-processor output directory.
sourceSets {
  main { java.srcDir("src/templates/java") }
  test { java.srcDir("src/testTemplates/java") }
}

dependencies {
  compileOnly(project(":mapsmith-codegen-annotations"))
  annotationProcessor(project(":mapsmith-codegen"))
  testCompileOnly(project(":mapsmith-codegen-annotations"))
  testAnnotationProcessor(project(":mapsmith-codegen"))
}

// Style meta-annotations and javax.annotation.processing.Generated are intentionally unclaimed.
tasks.withType<JavaCompile>().configureEach { options.compilerArgs.add("-Xlint:-processing") }

// Templates are compiled for type-checking only; their generated specializations are what runs.
val templateClasses = listOf("**/*Template.class", "**/*Template$*.class", "**/template/**")

val templateSources = listOf("**/*Template.java", "**/template/**")
val generatedSources =
    tasks.named<JavaCompile>("compileJava").flatMap { it.options.generatedSourceOutputDirectory }

tasks.named<Test>("test") { exclude(templateClasses) }

tasks.named<Jar>("jar") { exclude(templateClasses) }

tasks.named<Javadoc>("javadoc") {
  source(generatedSources)
  exclude(templateSources)
}

tasks
    .withType<Jar>()
    .matching { it.name == "sourcesJar" }
    .configureEach {
      exclude(templateSources)
      from(generatedSources)
    }

tasks.withType<JacocoReportBase>().configureEach {
  classDirectories.setFrom(
      sourceSets.main.get().output.classesDirs.asFileTree.matching { exclude(templateClasses) }
  )
  sourceDirectories.from(generatedSources)
}

tasks.named<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
  dependsOn(tasks.named("test"))
  executionData(layout.buildDirectory.file("jacoco/test.exec"))

  violationRules {
    rule {
      limit {
        counter = "LINE"
        value = "MISSEDCOUNT"
        maximum = BigDecimal.ZERO
      }
      limit {
        counter = "BRANCH"
        value = "MISSEDCOUNT"
        maximum = BigDecimal.ZERO
      }
    }
  }
}

tasks.named("check") { dependsOn(tasks.named("jacocoTestCoverageVerification")) }

// API compatibility: a minor or patch release must not break code written against the latest
// mapsmith-core release with the same major version (apiMajorVersion in gradle.properties). sigtest
// records that release's public API and checks this build's jar against it in source-compatibility
// mode, so removed or changed types and members fail the build while additions only warn.
val apiMajorVersion = providers.gradleProperty("apiMajorVersion").get().toInt()
val apiLine = "mapsmith-core $apiMajorVersion.x"

// A release must match the declared major version, and only its first release (X.0.0) may have no
// compatibility baseline. Snapshots skip the check until the major version has been released.
val apiBaselineRequired =
    Regex("""(\d+)\.(\d+)(?:\.(\d+))?""").matchEntire(version.toString())?.destructured?.let {
        (major, minor, patch) ->
      if (major.toInt() != apiMajorVersion) {
        throw GradleException(
            "Release $version does not match apiMajorVersion=$apiMajorVersion in gradle.properties"
        )
      }
      minor.toInt() > 0 || (patch.toIntOrNull() ?: 0) > 0
    } ?: false

// Detached, so the dependency on this module's own coordinates is not resolved to the project.
val apiBaseline =
    configurations
        .detachedConfiguration(
            dependencies.create(
                "$group:mapsmith-core:[$apiMajorVersion.0,${apiMajorVersion + 1}.0)"
            )
        )
        .apply {
          isTransitive = false
          // Fresh enough to pick up a new release, while keeping the configuration cache reusable.
          resolutionStrategy.cacheDynamicVersionsFor(1, TimeUnit.HOURS)
        }

val apiBaselineJars = apiBaseline.incoming.artifactView { lenient(true) }.files

val sigtest by
    configurations.creating {
      isCanBeConsumed = false
      isTransitive = false
    }

dependencies.add(sigtest.name, libs.sigtest)

val sigtestDir = layout.buildDirectory.dir("sigtest")
val baselineSignature = sigtestDir.map { it.file("baseline.sig") }

fun JavaExec.runSigtest(main: String, arguments: () -> List<String>) {
  group = "verification"
  classpath = sigtest
  javaLauncher = javaToolchains.launcherFor(java.toolchain)
  mainClass = main
  argumentProviders.add(CommandLineArgumentProvider(arguments))
  isIgnoreExitValue = true // checked by the caller: 95 means passed, 97 failed
}

val sigtestBaseline by
    tasks.registering(JavaExec::class) {
      description = "Records the public API of the latest $apiLine release."
      val jars = apiBaselineJars
      val line = apiLine
      val signature = baselineSignature
      inputs.files(jars).withNormalizer(ClasspathNormalizer::class)
      outputs.file(signature)
      onlyIf("a $apiLine release exists") { !jars.isEmpty }
      runSigtest("com.sun.tdk.signaturetest.Setup") {
        listOf(
            "-BootCP",
            "-Classpath",
            jars.asPath,
            "-Package",
            "name.mrkandreev.mapsmith",
            "-FileName",
            signature.get().asFile.path,
        )
      }
      doLast {
        val status = (this as JavaExec).executionResult.get().exitValue
        if (status != 95) {
          throw GradleException("sigtest could not record the $line API (status $status)")
        }
      }
    }

val sigtestCheck by
    tasks.registering(JavaExec::class) {
      description =
          "Checks that the public API is backward compatible with the latest $apiLine release."
      val jars = apiBaselineJars
      val line = apiLine
      val required = apiBaselineRequired
      val version = project.version.toString()
      val api = tasks.jar.flatMap { it.archiveFile }
      val signature = baselineSignature
      val report = sigtestDir.map { it.file("report.txt") }
      dependsOn(sigtestBaseline)
      inputs.files(api, signature)
      outputs.file(report)
      onlyIf("a $line release exists or one is required") { task ->
        val run = required || !jars.isEmpty
        if (!run) {
          task.logger.lifecycle("No $line release yet: skipping the API compatibility check.")
        }
        run
      }
      doFirst {
        if (jars.isEmpty) {
          throw GradleException("No $line release found to check $version against")
        }
      }
      runSigtest("com.sun.tdk.signaturetest.SignatureTest") {
        listOf(
            "-Static",
            "-Backward",
            "-Mode",
            "src",
            "-BootCP",
            "-FormatHuman",
            "-Classpath",
            api.get().asFile.path,
            "-Package",
            "name.mrkandreev.mapsmith",
            "-FileName",
            signature.get().asFile.path,
            "-Out",
            report.get().asFile.path,
        )
      }
      doLast {
        val status = (this as JavaExec).executionResult.get().exitValue
        if (status != 95) {
          val reportFile = report.get().asFile
          val errors = reportFile.readLines().filter { it.trimStart().startsWith("\"E") }
          throw GradleException(
              (listOf("The public API is not backward compatible with the latest $line release:") +
                      errors +
                      "Full report: $reportFile")
                  .joinToString("\n")
          )
        }
      }
    }

tasks.named("check") { dependsOn(sigtestCheck) }

mavenPublishing {
  coordinates(project.group.toString(), "mapsmith-core", project.version.toString())

  publishToMavenCentral(automaticRelease = true)
  signAllPublications()

  pom {
    name = "mapsmith-core"
    description = "High-performance primitive map implementations for Java."
    inceptionYear = "2026"
    url = "https://github.com/mrk-andreev/mapsmith"

    licenses {
      license {
        name = "MIT License"
        url = "https://opensource.org/license/mit/"
        distribution = "repo"
      }
    }

    developers {
      developer {
        id = "mrk-andreev"
        name = "Mark Andreev"
        url = "https://github.com/mrk-andreev"
      }
    }

    scm {
      url = "https://github.com/mrk-andreev/mapsmith"
      connection = "scm:git:https://github.com/mrk-andreev/mapsmith.git"
      developerConnection = "scm:git:ssh://git@github.com:mrk-andreev/mapsmith.git"
    }
  }
}
