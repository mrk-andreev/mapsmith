plugins { java }

// Map benchmarks are generated from src/jmhTemplates by the mapsmith-codegen processor: one
// {K}{V}MapBenchmark per key/value pair, comparing the generated primitive maps against a boxed
// java.util.HashMap. The templates compile in their own source set so JMH never sees them.
val jmhTemplates by sourceSets.creating { java.srcDir("src/jmhTemplates/java") }

val generatedBenchmarks =
    tasks.named<JavaCompile>(jmhTemplates.compileJavaTaskName).flatMap {
      it.options.generatedSourceOutputDirectory
    }

val jmh by
    sourceSets.creating {
      java.srcDir("src/jmh/java")
      resources.srcDir("src/jmh/resources")
      compileClasspath += sourceSets.main.get().output
      runtimeClasspath += output + compileClasspath
    }

listOf(jmh.compileClasspathConfigurationName, jmh.runtimeClasspathConfigurationName).forEach {
  configurations.named(it) { resolutionStrategy.failOnVersionConflict() }
}

dependencies {
  implementation(project(":mapsmith-core"))
  implementation(libs.jmh.core)
  implementation(libs.picocli)

  add(jmh.implementationConfigurationName, project(":mapsmith-core"))
  add(jmh.implementationConfigurationName, libs.jmh.core)
  add(jmh.implementationConfigurationName, libs.picocli)
  add(jmh.implementationConfigurationName, libs.agrona)
  add(jmh.implementationConfigurationName, libs.fastutil)
  add(jmh.implementationConfigurationName, libs.guava)
  add(jmh.implementationConfigurationName, libs.hppc)
  add(jmh.implementationConfigurationName, libs.eclipse.collections)
  add(jmh.annotationProcessorConfigurationName, libs.jmh.generator.annprocess)

  // Templates compile against mapsmith-core's class directory, which still contains the core
  // templates (they are only excluded from the published jar).
  add(jmhTemplates.implementationConfigurationName, project(":mapsmith-core"))
  add(jmhTemplates.implementationConfigurationName, libs.jmh.core)
  add(jmhTemplates.implementationConfigurationName, sourceSets.main.get().output)
  add(jmhTemplates.compileOnlyConfigurationName, project(":mapsmith-codegen-annotations"))
  add(jmhTemplates.annotationProcessorConfigurationName, project(":mapsmith-codegen"))
}

// Generated benchmarks are compiled with the hand-written ones but, like mapsmith-core's generated
// sources, stay out of the source set so Spotless and PMD only check hand-written code.
tasks.named<JavaCompile>(jmh.compileJavaTaskName) { source(generatedBenchmarks) }

// Style meta-annotations and javax.annotation.processing.Generated are intentionally unclaimed.
listOf(jmhTemplates.compileJavaTaskName, jmh.compileJavaTaskName).forEach {
  tasks.named<JavaCompile>(it) { options.compilerArgs.add("-Xlint:-processing") }
}

tasks.register<JavaExec>("jmh") {
  group = "benchmark"
  description = "Runs the JMH benchmarks."
  dependsOn(tasks.named(jmh.classesTaskName))
  classpath = jmh.runtimeClasspath
  mainClass = "org.openjdk.jmh.Main"
}

tasks.named("check") { dependsOn(tasks.named(jmh.compileJavaTaskName)) }
