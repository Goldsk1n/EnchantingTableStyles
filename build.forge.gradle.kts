// Forge nodes (versions/<minecraft>-forge): ModDevGradle's legacy Forge plugin. 1.20.1 carries the mod's Forge layer
// (package forge), with its own mixins (paintworks.forge.mixins.json, refmap made by Mixin's annotation processor).
plugins {
	`java-library`
	id("net.neoforged.moddev.legacyforge")
}

fun prop(name: String) = property(name).toString()

version = "${prop("mod.version")}+${sc.current.version}-forge"
group = prop("mod.group")
base.archivesName = prop("mod.id")
java.toolchain.languageVersion = JavaLanguageVersion.of(prop("java").toInt())

repositories {
	mavenCentral()
}


sourceSets.main {
	java {
		exclude("com/goldskinmc/paintworks/fabric/**", "com/goldskinmc/paintworks/neoforge/**")
	}
	resources {
		exclude("fabric.mod.json", "META-INF/neoforge.mods.toml", "paintworks.mixins.json", "paintworks.fabric.mixins.json")
	}
}

legacyForge {
	version = "${prop("deps.minecraft")}-${prop("deps.forge")}"
	if (hasProperty("deps.parchment")) parchment {
		val (mc, ver) = prop("deps.parchment").split(':')
		minecraftVersion = mc
		mappingsVersion = ver
	}
	runs {
		register("client") {
			client()
			gameDirectory = file("run")
			programArguments.addAll("--width", "1280", "--height", "720")
		}
		register("server") {
			server()
			gameDirectory = file("run-server")
			programArgument("--nogui")
		}
	}
	mods {
		register(prop("mod.id")) {
			sourceSet(sourceSets.main.get())
		}
	}
}

dependencies {
	annotationProcessor("org.spongepowered:mixin:0.8.5:processor")
	// The core's tests run on every node (each version's Java and libraries)
	testImplementation(platform("org.junit:junit-bom:5.11.4"))
	testImplementation("org.junit.jupiter:junit-jupiter")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
	useJUnitPlatform()
}

mixin {
	add(sourceSets.main.get(), "paintworks.refmap.json")
	config("paintworks.forge.mixins.json")
}

tasks.jar {
	manifest.attributes("MixinConfigs" to "paintworks.forge.mixins.json")
}

tasks.processResources {
	val props = mapOf(
		"mod_id" to prop("mod.id"), "mod_name" to prop("mod.name"), "mod_version" to version.toString(),
		"mod_license" to prop("mod.license"), "minecraft_range" to prop("deps.minecraft_range"),
		"forge_range" to prop("deps.forge_range")
	)
	inputs.properties(props)
	filesMatching("META-INF/mods.toml") { expand(props) }
	dependsOn("stonecutterGenerate")
}

tasks.withType<JavaCompile>().configureEach {
	options.encoding = "UTF-8"
	options.release = prop("java").toInt()
}

tasks.named("createMinecraftArtifacts") {
	dependsOn("stonecutterGenerate")
}

// Developer additions, kept outside this repository: -Ppaintworks_mod_dev_extras=<folder>
providers.gradleProperty("paintworks_mod_dev_extras").orNull?.let { apply(from = "$it/dev-extras-mod-forge.gradle") }
