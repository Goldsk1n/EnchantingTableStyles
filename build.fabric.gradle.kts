// Fabric nodes (versions/<minecraft>-fabric): Fabric Loom through loom-back-compat, which picks the remapping Loom for
// obfuscated versions (1.21.x) and the plain one for 26.x. Both carry the shared code (common); the Fabric layer is
// fabric/legacy before 26.x and fabric/modern on 26.x.
plugins {
	id("dev.kikugie.loom-back-compat")
}

fun prop(name: String) = property(name).toString()

val modern = sc.current.parsed >= "26"
// 26.x renamed ResourceLocation to Identifier (the source is written for 1.21.1)
sc.replacements.string(modern) { replace("ResourceLocation", "Identifier") }
// Jars as the GoldskinMC mods name theirs: enchantingtablestyles-fabric-<minecraft>-<version>.jar, a plain version inside
version = prop("mod.version")
group = prop("mod.group")
base.archivesName = "${prop("mod.id")}-fabric-${sc.current.version}"
java.toolchain.languageVersion = JavaLanguageVersion.of(prop("java").toInt())

repositories {
	maven("https://maven.parchmentmc.org") { name = "ParchmentMC" }
	maven("https://api.modrinth.com/maven") { name = "Modrinth"; content { includeGroup("maven.modrinth") } }
}

sourceSets.main {
	java {
		exclude("com/goldskinmc/enchantingtablestyles/neoforge/**", "com/goldskinmc/enchantingtablestyles/forge/**")
		// The 26.x port (BlockStateModel; the core's quad painting is for the older model classes) and the 1.21.x layer
		// 26.x: the shared code without the developer's tools (Brush, Scraper, commands, light stain: never in the release),
		// the pre-26 model wrapper and quad painting, and EMI's plugin (EMI has no 26.x build)
		if (modern) exclude("com/goldskinmc/enchantingtablestyles/fabric/legacy/**",
			"com/goldskinmc/enchantingtablestyles/common/BrushItem.java", "com/goldskinmc/enchantingtablestyles/common/ScraperItem.java",
			"com/goldskinmc/enchantingtablestyles/common/PaintCommands.java", "com/goldskinmc/enchantingtablestyles/common/client/ClientBrush.java",
			"com/goldskinmc/enchantingtablestyles/common/client/LiftedSprites.java", "com/goldskinmc/enchantingtablestyles/common/client/WrappedModel.java",
			"com/goldskinmc/enchantingtablestyles/common/compat/emi/**",
			"com/goldskinmc/enchantingtablestyles/core/PaintedQuads.java", "com/goldskinmc/enchantingtablestyles/core/RenderSettings.java")
		else exclude("com/goldskinmc/enchantingtablestyles/fabric/modern/**", "com/goldskinmc/enchantingtablestyles/common/mixin26/**")
	}
	resources {
		exclude("META-INF/neoforge.mods.toml", "META-INF/mods.toml", "pack.mcmeta", "enchantingtablestyles.forge.mixins.json")
		// Each Minecraft's own Fabric mixins, and the book's mask where its texture is (26.x moved it into entity/enchantment/)
		if (modern) exclude("enchantingtablestyles.fabric.mixins.json", "assets/enchantingtablestyles/regions/minecraft/entity/enchanting_table_book.*")
		else exclude("enchantingtablestyles.fabric26.mixins.json", "enchantingtablestyles.mixins26.json",
			"assets/enchantingtablestyles/regions/minecraft/entity/enchantment/**")
	}
}

dependencies {
	minecraft("com.mojang:minecraft:${prop("deps.minecraft")}")
	if (!modern) {
		mappings(loom.layered {
			officialMojangMappings()
			if (hasProperty("deps.parchment")) {
				val (mc, ver) = prop("deps.parchment").split(':')
				parchment("org.parchmentmc.data:parchment-$mc:$ver@zip")
			}
		})
	}
	// -Pfabric_floor=true runs dev on the oldest loader and Fabric API players may have, to check the floors hold
	val floor = providers.gradleProperty("fabric_floor").getOrElse("false").toBoolean()
	modImplementation("net.fabricmc:fabric-loader:${prop(if (floor) "deps.fabric_loader_floor" else "deps.fabric_loader")}")
	// Compiled against the oldest Fabric API players may run (deps.fabric_api_floor, the floor in fabric.mod.json), run on the newest
	modCompileOnly("net.fabricmc.fabric-api:fabric-api:${prop("deps.fabric_api_floor")}")
	modRuntimeOnly("net.fabricmc.fabric-api:fabric-api:${prop(if (floor) "deps.fabric_api_floor" else "deps.fabric_api")}")
	// JEI on 26.x (EMI has no 26.x build): its plugin API, and in dev runs with -Pdev_jei=true JEI and its config library
	if (modern) {
		compileOnly("maven.modrinth:jei:M6ByCb5N") { isTransitive = false }
		if (providers.gradleProperty("dev_jei").getOrElse("false").toBoolean()) {
			runtimeOnly("maven.modrinth:jei:M6ByCb5N") { isTransitive = false }
			runtimeOnly("maven.modrinth:mezzconfig:26GXFp06") { isTransitive = false }
		}
	}
	if (!modern) {
		// Recipe viewers (optional): their plugin APIs for common/compat, which show the part recipe. Dev runs load one with
		// -Pdev_jei=true or -Pdev_emi=true; never shipped
		modCompileOnly("maven.modrinth:jei:rgEqZub8") { isTransitive = false }
		modCompileOnly("maven.modrinth:emi:on5GT1qh") { isTransitive = false }
		if (providers.gradleProperty("dev_jei").getOrElse("false").toBoolean()) {
		modRuntimeOnly("maven.modrinth:jei:rgEqZub8") { isTransitive = false }
		modRuntimeOnly("maven.modrinth:mezzconfig:kgMiIa84") { isTransitive = false } // JEI's own config library
	}
		if (providers.gradleProperty("dev_emi").getOrElse("false").toBoolean()) modRuntimeOnly("maven.modrinth:emi:on5GT1qh") { isTransitive = false }
		// The One Probe 1.21.1-12.0.9-fabric and its Forge Config API Port, for looking at tables by hand (-Pdev_top=true); never shipped
		if (providers.gradleProperty("dev_top").getOrElse("false").toBoolean()) {
			modRuntimeOnly("maven.modrinth:the-one-probe:ru2O1uxq") { isTransitive = false }
			modRuntimeOnly("maven.modrinth:forge-config-api-port:N5qzq0XV") { isTransitive = false }
			// Night Config rides inside Forge Config API Port's jar, which dev runs do not unpack
			runtimeOnly("com.electronwill.night-config:core:3.8.0")
			runtimeOnly("com.electronwill.night-config:toml:3.8.0")
		}
	}

	// The core's tests run on every node (each version's Java and libraries)
	testImplementation(platform("org.junit:junit-bom:5.11.4"))
	testImplementation("org.junit.jupiter:junit-jupiter")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
	useJUnitPlatform()
}

// The dedicated server keeps a folder of its own, apart from the client's run/
loom.runs.named("server") { runDir("run-server") }

tasks.processResources {
	val pkg = if (modern) "modern" else "legacy"
	val props = mapOf(
		"mod_id" to prop("mod.id"), "mod_name" to prop("mod.name"), "mod_version" to version.toString(),
		"mod_license" to prop("mod.license"), "minecraft_range" to prop("deps.minecraft_range"),
		"fabric_loader" to prop("deps.fabric_loader_floor"), "fabric_api" to prop("deps.fabric_api_floor"), "java" to prop("java"),
		"main_entry" to "com.goldskinmc.enchantingtablestyles.fabric.$pkg.EnchantingTableStylesFabric",
		"client_entry" to if (modern) "com.goldskinmc.enchantingtablestyles.fabric.modern.EnchantingTableStylesFabricClient"
			else "com.goldskinmc.enchantingtablestyles.fabric.legacy.client.EnchantingTableStylesFabricClient"
	)
	inputs.properties(props)
	filesMatching("fabric.mod.json") {
		expand(props)
		// The 26.x probe has no mixins yet (the template stays valid JSON for Loom, which reads it for the refmap)
		// 26.x: its own Fabric mixins, no EMI plugin
		if (modern) filter { line -> if (line.contains("compat.emi")) "" else line.replace("\"enchantingtablestyles.fabric.mixins.json\"",
			"\"enchantingtablestyles.fabric26.mixins.json\", \"enchantingtablestyles.mixins26.json\"") }
	}
	// 26.x builds no light stain (a developer's tool): its atlas source type is not registered there
	if (modern) filesMatching("assets/minecraft/atlases/blocks.json") { filter { line -> line.replace(",{\"type\":\"enchantingtablestyles:lifted\"}", "") } }
	dependsOn("stonecutterGenerate")
}

tasks.withType<JavaCompile>().configureEach {
	options.encoding = "UTF-8"
	if (modern) options.compilerArgs.addAll(listOf("-Xmaxerrs", "1000"))
	options.release = prop("java").toInt()
}

// Developer additions (1.21.x only), kept outside this repository: -Ppaintworks_mod_dev_extras=<folder>
providers.gradleProperty("paintworks_mod_dev_extras").orNull?.let { apply(from = "$it/dev-extras-mod-fabric.gradle") }

// The MIT licence travels inside every jar
tasks.withType<Jar>().configureEach {
	from(rootProject.file("LICENSE")) { rename { "LICENSE_enchantingtablestyles" } }
}
