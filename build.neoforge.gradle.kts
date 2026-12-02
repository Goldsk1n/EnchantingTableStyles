// NeoForge nodes (versions/<minecraft>-neoforge): ModDevGradle. The main version, 1.21.1, carries every feature; 26.x the
// release without the developer's tools and the viewers' plugins, as Fabric 26.x.
plugins {
	`java-library`
	id("net.neoforged.moddev")
}

fun prop(name: String) = property(name).toString()

val modern = sc.current.parsed >= "26"
// 26.x renamed ResourceLocation to Identifier (the source is written for 1.21.1)
sc.replacements.string(modern) { replace("ResourceLocation", "Identifier") }

// Jars as the GoldskinMC mods name theirs: enchantingtablestyles-neoforge-<minecraft>-<version>.jar, a plain version inside
version = prop("mod.version")
group = prop("mod.group")
base.archivesName = "${prop("mod.id")}-neoforge-${sc.current.version}"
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
		// 26.x: the shared code without the developer's tools, the pre-26 model wrappers and quad painting, EMI's plugin
		// (no 26.x build; as Fabric 26.x); before 26.x, the 26.x mixins
		if (modern) exclude("com/goldskinmc/enchantingtablestyles/common/BrushItem.java", "com/goldskinmc/enchantingtablestyles/common/ScraperItem.java",
			"com/goldskinmc/enchantingtablestyles/common/PaintCommands.java", "com/goldskinmc/enchantingtablestyles/common/client/ClientBrush.java",
			"com/goldskinmc/enchantingtablestyles/common/client/LiftedSprites.java", "com/goldskinmc/enchantingtablestyles/common/client/WrappedModel.java",
			"com/goldskinmc/enchantingtablestyles/common/compat/emi/**", "com/goldskinmc/enchantingtablestyles/core/PaintedQuads.java",
			"com/goldskinmc/enchantingtablestyles/core/RenderSettings.java", "com/goldskinmc/enchantingtablestyles/neoforge/client/PaintedBlockModel.java",
			"com/goldskinmc/enchantingtablestyles/neoforge/client/PaintedItemModel.java", "com/goldskinmc/enchantingtablestyles/neoforge/client/OverlayPaint.java",
			"com/goldskinmc/enchantingtablestyles/neoforge/client/ClientEvents.java")
		else exclude("com/goldskinmc/enchantingtablestyles/common/mixin26/**", "com/goldskinmc/enchantingtablestyles/neoforge/client/PaintedBlockStateModel.java",
			"com/goldskinmc/enchantingtablestyles/neoforge/client/ModernClientEvents.java")
	}
	resources {
		exclude("fabric.mod.json", "META-INF/mods.toml", "pack.mcmeta", "enchantingtablestyles.forge.mixins.json", "enchantingtablestyles.fabric.mixins.json",
			"enchantingtablestyles.fabric26.mixins.json")
		// The book's mask where its texture is (26.x moved it into entity/enchantment/), and the 26.x mixins on 26.x only
		if (modern) exclude("assets/enchantingtablestyles/regions/minecraft/entity/enchanting_table_book.*")
		else exclude("assets/enchantingtablestyles/regions/minecraft/entity/enchantment/**", "enchantingtablestyles.mixins26.json")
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
			// -Pwindow=1920x1080 for bigger screenshots; 1280x720 otherwise
			val (w, h) = providers.gradleProperty("window").getOrElse("1280x720").split("x")
			programArguments.addAll("--width", w, "--height", h)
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
	// JEI on 26.x (EMI has no 26.x build): its plugin API, and in dev runs with -Pdev_jei=true JEI and its config library
	if (modern) {
		compileOnly("maven.modrinth:jei:YzkPlZFG") { isTransitive = false }
		if (providers.gradleProperty("dev_jei").getOrElse("false").toBoolean()) {
			runtimeOnly("maven.modrinth:jei:YzkPlZFG") { isTransitive = false }
			runtimeOnly("maven.modrinth:mezzconfig:Y5gRtxs4") { isTransitive = false }
		}
		// The One Probe 26.3_neo-16.0.2, for looking at tables by hand (-Pdev_top=true); never shipped
		if (providers.gradleProperty("dev_top").getOrElse("false").toBoolean()) {
			runtimeOnly("maven.modrinth:the-one-probe:4Sv5m0eH") { isTransitive = false }
		}
	}
	if (!modern) {
		compileOnly("maven.modrinth:jei:zHNxmOqp") { isTransitive = false }
		compileOnly("maven.modrinth:emi:5sIPA1To") { isTransitive = false }
		if (providers.gradleProperty("dev_jei").getOrElse("false").toBoolean()) {
			runtimeOnly("maven.modrinth:jei:zHNxmOqp") { isTransitive = false }
		}
		if (providers.gradleProperty("dev_emi").getOrElse("false").toBoolean()) {
			runtimeOnly("maven.modrinth:emi:5sIPA1To") { isTransitive = false }
		}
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
	filesMatching("META-INF/neoforge.mods.toml") {
		expand(props)
		// 26.x: the shared 26.x mixins too, and the logo as a square icon (NeoForge 26.x warns on logoFile at every launch)
		if (modern) filter { line -> when {
			line.startsWith("config = ") -> "$line\n\n[[mixins]]\nconfig = \"enchantingtablestyles.mixins26.json\""
			line.startsWith("logoFile = ") -> line.replace("logoFile", "iconFile")
			else -> line
		} }
	}
	// 26.x builds no light stain (a developer's tool): its atlas source type is not registered there
	if (modern) filesMatching("assets/minecraft/atlases/blocks.json") { filter { line -> line.replace(",{\"type\":\"enchantingtablestyles:lifted\"}", "") } }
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

// The MIT licence travels inside every jar
tasks.withType<Jar>().configureEach {
	from(rootProject.file("LICENSE")) { rename { "LICENSE_enchantingtablestyles" } }
}
