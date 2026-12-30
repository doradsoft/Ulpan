import com.android.build.api.artifact.ScopedArtifact
import com.android.build.api.variant.ScopedArtifacts
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.Opcodes
import java.util.zip.ZipFile

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val impact = providers.gradleProperty("ulpanImpact").orNull == "true"
val python = if (System.getProperty("os.name").startsWith("Windows")) "python" else "python3"
// Gradle rechecks the output when reusing its configuration cache after a commit.
val (appVersion, appBuild) = providers.exec {
    workingDir(rootDir.parentFile)
    commandLine(python, "tools/app_version.py")
}.standardOutput.asText.get().trim().split(" ")
val jacocoVersion = "0.8.14"
// Only the Play workflow sets these. Without them the app sends no analytics.
val gaId = providers.environmentVariable("GA_ID").getOrElse("")
val gaSecret = providers.environmentVariable("GA_SECRET").getOrElse("")
// Comma-separated Game names for a review build. Empty, the default, offers every game.
val reviewGames = providers.gradleProperty("reviewGames").getOrElse("")

val promptAssets = layout.buildDirectory.dir("generated/noaPrompts").get().asFile
val unpackPrompts by tasks.registering(Sync::class) {
    from(zipTree("src/main/noa-prompts.zip"))
    into(promptAssets)
}
tasks.named("preBuild") { dependsOn(unpackPrompts) }

// Keep Microsoft's Java API and JNI bridge. Produce one AAR for all variants and ABIs.
val stockVoice = "com.microsoft.onnxruntime:onnxruntime-android:1.23.2"
val voiceSource = configurations.detachedConfiguration(dependencies.create("$stockVoice@aar"))
val voiceAar = layout.buildDirectory.file("generated/voice/onnxruntime-android.aar")
val voiceDirectory = rootProject.file("../native/voice/android")
val prepareVoiceRuntime = tasks.register<Exec>("prepareVoiceRuntime") {
    val script = rootProject.file("package_voice.py")
    val source = voiceSource.elements.map { it.single().asFile.absolutePath }
    inputs.file(script)
    inputs.dir(voiceDirectory).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.files(voiceSource).withPathSensitivity(PathSensitivity.NONE)
    outputs.file(voiceAar)
    commandLine(python, script, voiceDirectory, voiceAar.get().asFile)
    argumentProviders.add(CommandLineArgumentProvider { listOf(source.get()) })
}
val testVoicePackaging = tasks.register<Exec>("testVoicePackaging") {
    dependsOn(prepareVoiceRuntime)
    val source = voiceSource.elements.map { it.single().asFile.absolutePath }
    commandLine(python, rootProject.file("test_package_voice.py"), voiceDirectory, voiceAar.get().asFile)
    argumentProviders.add(CommandLineArgumentProvider { listOf(source.get()) })
}
tasks.named("check") { dependsOn(testVoicePackaging) }

android {
    namespace = "com.doradsoft.ulpan"
    compileSdk = 37
    compileSdkMinor = 1
    buildToolsVersion = "36.1.0"

    defaultConfig {
        applicationId = "com.doradsoft.ulpan"
        minSdk = 26
        targetSdk = 36
        versionCode = appBuild.toInt()
        versionName = appVersion
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "REVIEW_GAMES", "\"$reviewGames\"")
        buildConfigField("String", "GA_ID", "\"$gaId\"")
        buildConfigField("String", "GA_SECRET", "\"$gaSecret\"")
    }

    buildTypes {
        getByName("release") {
            // Lessons also look up illustrations by name. Shrink code only.
            isMinifyEnabled = true
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // The release code, installable for the performance tests in :benchmark.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
        // Development and performance builds send no analytics, even when the keys are in the environment.
        for (name in listOf("debug", "benchmark")) getByName(name) {
            buildConfigField("String", "GA_ID", "\"\"")
            buildConfigField("String", "GA_SECRET", "\"\"")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    if (impact) {
        buildTypes.getByName("debug").enableAndroidTestCoverage = true
        testCoverage.jacocoVersion = jacocoVersion
        sourceSets.getByName("test").kotlin.directories.addAll(listOf("src/impact/java", "src/impactJvm/java"))
        sourceSets.getByName("androidTest").kotlin.directories.addAll(listOf("src/impact/java", "src/impactAndroid/java"))
    }
    // Package the same privacy policy served by GitHub Pages for offline reading.
    sourceSets.getByName("main").assets.srcDir("../../docs")
    sourceSets.getByName("main").assets.srcDir(promptAssets)
    androidResources { noCompress += "onnx" }
    val devAbi = providers.gradleProperty("devAbi").orNull
    splits {
        abi {
            isEnable = true
            reset()
            if (devAbi != null) {
                include(devAbi)
                isUniversalApk = false
            } else {
                include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
                isUniversalApk = true
            }
        }
    }
}

// Keep local debug APKs compact. Release and benchmark load native code directly from the APK.
androidComponents.onVariants(androidComponents.selector().withBuildType("debug")) {
    it.packaging.jniLibs.useLegacyPackaging.set(true)
}

dependencies {
    val compose = platform("androidx.compose:compose-bom:2026.05.01")
    implementation(compose)
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("io.github.doradsoft:flip-book:0.1.6")
    val reducedVoice = files(voiceAar).builtBy(prepareVoiceRuntime)
    // The stock comparison is available for local measurements only. Never change a release.
    releaseImplementation(reducedVoice)
    val compareStock = providers.gradleProperty("stockVoiceRuntime").orNull == "true"
    debugImplementation(if (compareStock) stockVoice else reducedVoice)
    add("benchmarkImplementation", if (compareStock) stockVoice else reducedVoice)

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(compose)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// Read the compiler's SourceFile attribute, including Kotlin file facades and synthetic classes.
abstract class ImpactMap : DefaultTask() {
    @get:Classpath abstract val jars: ListProperty<RegularFile>
    @get:Classpath abstract val dirs: ListProperty<Directory>
    @get:OutputFile abstract val output: RegularFileProperty

    @TaskAction fun writeMap() {
        val classes = sortedMapOf<String, String>()
        fun read(bytes: ByteArray) {
            val reader = ClassReader(bytes)
            val name = reader.className
            if (name.endsWith("/BuildConfig")) return // Generated, with no source file to cover
            reader.accept(object : ClassVisitor(Opcodes.ASM9) {
                override fun visitSource(source: String?, debug: String?) {
                    if (source != null) classes[name] = name.substringBeforeLast('/') + "/" + source
                }
            }, ClassReader.SKIP_CODE or ClassReader.SKIP_FRAMES)
        }
        for (dir in dirs.get()) dir.asFile.walkTopDown().filter { it.extension == "class" }.forEach { read(it.readBytes()) }
        for (jar in jars.get()) ZipFile(jar.asFile).use { zip ->
            for (entry in zip.entries()) if (entry.name.endsWith(".class")) read(zip.getInputStream(entry).use { it.readBytes() })
        }
        check(classes.isNotEmpty()) { "No debug app classes found" }
        output.get().asFile.bufferedWriter().use { writer ->
            for ((name, source) in classes) {
                // A Kotlin inlined lambda can name the library's source instead of its enclosing file.
                val owner = classes[name.substringBefore('$')] ?: source
                writer.appendLine("$name\tandroid/app/src/main/java/$owner")
            }
        }
    }
}

if (impact) {
    val agent = configurations.create("impactAgent")
    dependencies {
        add(agent.name, "org.jacoco:org.jacoco.agent:$jacocoVersion:runtime")
        testImplementation("org.jacoco:org.jacoco.core:$jacocoVersion")
        androidTestImplementation("org.jacoco:org.jacoco.core:$jacocoVersion")
    }
    val impactDir = layout.buildDirectory.dir("impact")
    val mapping = tasks.register<ImpactMap>("impactMap") {
        output.set(impactDir.map { it.file("classes.tsv") })
    }
    androidComponents.onVariants(androidComponents.selector().withBuildType("debug")) { variant ->
        variant.artifacts.forScope(ScopedArtifacts.Scope.PROJECT).use(mapping)
            .toGet(ScopedArtifact.CLASSES, ImpactMap::jars, ImpactMap::dirs)
    }
    val agentFiles = files(agent)
    val tests = providers.gradleProperty("impactTests")
    tasks.register<JavaExec>("impactLines") {
        val unit = tasks.named<Test>("testDebugUnitTest").get()
        dependsOn(mapping, unit.testClassesDirs)
        classpath = unit.classpath
        mainClass.set("com.doradsoft.ulpan.impact.ImpactLines")
        args(impactDir.get().asFile)
    }
    tasks.register<JavaExec>("impactTest") {
        val unit = tasks.named<Test>("testDebugUnitTest").get()
        val testClasses = unit.testClassesDirs
        dependsOn(mapping, testClasses)
        classpath = unit.classpath
        mainClass.set("com.doradsoft.ulpan.impact.ImpactRunner")
        enableAssertions = true
        args(impactDir.get().asFile, tests.orNull ?: "--all")
        jvmArgumentProviders.add(JacocoAgentArgs(agentFiles))
        argumentProviders.add(TestDirsArgs(testClasses))
    }
}

class JacocoAgentArgs(@get:Classpath val agentJars: FileCollection) : CommandLineArgumentProvider {
    override fun asArguments(): Iterable<String> =
        listOf("-javaagent:${agentJars.singleFile.absolutePath}=output=none,includes=com.doradsoft.ulpan.*")
}

class TestDirsArgs(
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    val dirs: FileCollection,
) : CommandLineArgumentProvider {
    override fun asArguments(): Iterable<String> = dirs.files.map { it.absolutePath }
}
