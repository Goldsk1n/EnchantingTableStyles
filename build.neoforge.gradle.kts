// NeoForge nodes (versions/<minecraft>-neoforge): ModDevGradle. The main version, 1.21.1, carries every feature.
plugins {
	`java-library`
	id("net.neoforged.moddev")
}

fun prop(name: String) = property(name).toString()

version = "${prop("mod.version")}+${sc.current.version}-neoforge"
group = prop("mod.group")
base.archivesName = prop("mod.id")
java.toolchain.languageVersion = JavaLanguageVersion.of(prop("java").toInt())

repositories {
	mavenCentral()
	exclusiveContent {
		forRepository { maven("https://api.modrinth.com/maven") }
		filter { includeGroup("maven.modrinth") }
	}
}

// Code for the other loaders, and the stand-ins other nodes use, stays out of this build
sourceSets.main {
	java {
		exclude("com/goldskinmc/enchantingtablestyles/fabric/**", "com/goldskinmc/enchantingtablestyles/forge/**")
	}
	resources {
		exclude("fabric.mod.json", "META-INF/mods.toml", "pack.mcmeta", "enchantingtablestyles.forge.mixins.json", "enchantingtablestyles.fabric.mixins.json",
			"enchantingtablestyles.fabric26.mixins.json", "assets/enchantingtablestyles/regions/minecraft/entity/enchantment/**")
	}
}

neoForge {
	version = prop("deps.neoforge")
	if (hasProperty("deps.parchment")) parchment {
		val (mc, ver) = prop("deps.parchment").split(':')
		minecraftVersion = mc
		mappingsVersion = ver
	}
	runs {
		register("client") {
			client()
			jvmArgument("-Xmx4G")
			programArguments.addAll("--width", "1280", "--height", "720")
		}
		register("server") {
			server()
			programArgument("--nogui")
		}
		configureEach {
			gameDirectory = file(if (name == "server") "run-server" else "run")
			logLevel = org.slf4j.event.Level.INFO
		}
	}
	mods {
		register(prop("mod.id")) {
			sourceSet(sourceSets.main.get())
		}
	}
}

dependencies {
	// Recipe viewers (optional): their plugin APIs for neoforge/compat, which show the part recipe. Dev runs load one with
	// -Pdev_jei=true or -Pdev_emi=true; never shipped
	compileOnly("maven.modrinth:jei:zHNxmOqp") { isTransitive = false }
	compileOnly("maven.modrinth:emi:5sIPA1To") { isTransitive = false }
	if (providers.gradleProperty("dev_jei").getOrElse("false").toBoolean()) {
		runtimeOnly("maven.modrinth:jei:zHNxmOqp") { isTransitive = false }
	}
	if (providers.gradleProperty("dev_emi").getOrElse("false").toBoolean()) {
		runtimeOnly("maven.modrinth:emi:5sIPA1To") { isTransitive = false }
	}
	testImplementation(platform("org.junit:junit-bom:5.11.4"))
	testImplementation("org.junit.jupiter:junit-jupiter")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
	useJUnitPlatform()
}

tasks.processResources {
	val props = mapOf(
		"mod_id" to prop("mod.id"), "mod_name" to prop("mod.name"), "mod_version" to version.toString(),
		"mod_license" to prop("mod.license"), "minecraft_range" to prop("deps.minecraft_range"),
		"neoforge_range" to prop("deps.neoforge_range")
	)
	inputs.properties(props)
	filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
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
providers.gradleProperty("paintworks_mod_dev_extras").orNull?.let { apply(from = "$it/dev-extras-mod-neoforge.gradle") }
