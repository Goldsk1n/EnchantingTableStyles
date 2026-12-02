// One source tree built for several Minecraft versions and loaders with Stonecutter (owner, Nov 26, 2026: reach is the
// mod's main strength). Each node is versions/<minecraft>-<loader>, built by build.<loader>.gradle.kts. The layout follows
// rotgruengelb's stonecutter-mod-template (MIT), without its Kotlin, KSP and publishing tooling.
pluginManagement {
	repositories {
		mavenCentral()
		gradlePluginPortal()
		maven("https://maven.fabricmc.net/") { name = "Fabric" }
		maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
		maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
		maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
		maven("https://maven.parchmentmc.org") { name = "ParchmentMC" }
	}
}

plugins {
	id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
	id("dev.kikugie.stonecutter") version "0.10"
	id("dev.kikugie.loom-back-compat") version "0.4.3"
}

stonecutter {
	create(rootProject) {
		fun node(minecraft: String, vararg loaders: String) =
			loaders.forEach { version("$minecraft-$it", minecraft).buildscript = "build.$it.gradle.kts" }

		node("1.21.1", "neoforge", "fabric")
		node("1.20.1", "forge")
		node("26.3", "fabric", "neoforge")
		node("26.2", "fabric")

		// The node the shared src/ tree is written for (the main version)
		vcsVersion = "1.21.1-neoforge"
	}
}

rootProject.name = "enchantingtablestyles"
