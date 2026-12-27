import za.co.neroland.gradle.nerolandNode

// A NeoForge node (:neoforge:<mc>). Everything shared - ModDevGradle, common/ source, Maven publishing, Neroland
// Core, Sentry JarJar, unit tests, neoforge.mods.toml tokens, the wiki bundle, runs, ecjCheck - is
// za.co.neroland.neoforge; this file holds what NeroCoasters does differently.
plugins {
    id("za.co.neroland.neoforge")
}

// Nerospace, compileOnly against its public API (compat/nerospace); never shipped or required.
dependencies {
    nerolandNode.siblingCompileOnly("nerospace", rootProject.property("nerospace_version").toString())
}

// The shared unit tests also read fixtures from common/src/test/resources.
sourceSets.test.get().resources.srcDir("${rootProject.projectDir}/common/src/test/resources")

// Server GameTests, on the 26.4.1 NeoForge cell only: a source set of its own (neoforge/src/gametest, mod id
// nerocoasters_gametest) that only the gameTestServer run loads, so nothing in it reaches the shipped jar.
// Run: gradlew :neoforge:26.4.1:runGameTestServer (a failed test fails the task).
if (nerolandNode.mc == "26.4.1") {
    val gametest = sourceSets.maybeCreate("gametest").apply {
        compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath
        runtimeClasspath += sourceSets.main.get().output
    }
    neoForge {
        addModdingDependenciesTo(gametest)
        runs {
            register("gameTestServer") {
                type.set("gameTestServer")
                gameDirectory.set(file("runs/gametest"))
                systemProperty("neoforge.enabledGameTestNamespaces", "nerocoasters_gametest")
            }
        }
        mods {
            register("nerocoasters_gametest") {
                sourceSet(gametest)
            }
        }
    }
    neoForge.runs.configureEach {
        val run = this
        run.loadedMods.set(if (run.name == "gameTestServer")
            listOf(neoForge.mods.getByName("nerocoasters"), neoForge.mods.getByName("nerocoasters_gametest"))
        else
            listOf(neoForge.mods.getByName("nerocoasters")))
    }
}
