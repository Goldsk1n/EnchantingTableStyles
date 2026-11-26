// The Stonecutter controller: plugins every node may apply, the active node, and the constants code can test with
// //? if neoforge { ... //?}
plugins {
	id("net.neoforged.moddev") version "2.0.148" apply false
	id("net.neoforged.moddev.legacyforge") version "2.0.148" apply false
}

stonecutter active "1.21.1-neoforge"

stonecutter parameters {
	constants.match(current.project.substringAfterLast('-'), "fabric", "neoforge", "forge")
}
