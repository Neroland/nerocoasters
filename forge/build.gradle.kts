import za.co.neroland.gradle.nerolandNode

// A MinecraftForge node (:forge:<mc>). Everything shared - ForgeGradle, JarJar, the legacy renamer and mixin refmap,
// common/ source, Maven publishing, Neroland Core, Sentry, mods.toml tokens, the wiki bundle, runs, ecjCheck - is
// za.co.neroland.forge; this file holds what NeroCoasters does differently.
plugins {
    id("za.co.neroland.forge")
}

// Nerospace, compileOnly against its public API (compat/nerospace); never shipped or required.
dependencies {
    nerolandNode.siblingCompileOnly("nerospace", rootProject.property("nerospace_version").toString())
}
