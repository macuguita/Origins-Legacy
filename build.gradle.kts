plugins {
	id("net.fabricmc.fabric-loom") version "1.16-SNAPSHOT"
	`maven-publish`
	id("me.modmuss50.mod-publish-plugin") version "0.7.+"
	id("co.uzzu.dotenv.gradle") version "4.0.0"
}

base {
	archivesName.set(project.property("archives_base_name") as String)
}

version = "${project.property("mod_version")}+${project.property("minecraft_version")}"

if (System.getenv("GITHUB_TAG") != null) {
	version = System.getenv("GITHUB_TAG") // I hope I actually keep proper track of this. If not, yell at me.
}

group = project.property("maven_group") as String

allprojects {
	repositories {
		maven("https://maven.parchmentmc.org")
	}
}

subprojects {
	apply(plugin = "net.fabricmc.fabric-loom")

	loom {
		mixin {
			showMessageTypes.set(true)

			messages.set(mutableMapOf(
				"ACCESSOR_TARGET_NOT_FOUND" to "disabled",

				// Make sure that we don't accidentally leave broken mixins. This happens a lot, I don't know why the hell these aren't error-level by default.
				"MIXIN_SOFT_TARGET_NOT_RESOLVED" to "error",
				"TARGET_ELEMENT_NOT_FOUND" to "error",
				//"NO_OBFDATA_FOR_METHOD" to "error",
				"MISSING_INJECTOR_DESC_SINGLETARGET" to "error"
			))
		}
	}
}

loom {
	runs {
		register("clientOrigins") {
			client()
			name = "Minecraft Client origins"
			programArgs.add("--username=macuguita")
			programArgs.add("--uuid=0e56050b-ee27-478a-a345-d2b384919081")
		}
	}
}

repositories {
	maven("https://maven.ladysnake.org/releases") {
		name = "Ladysnake Mods"
	}
	maven("https://maven.cafeteria.dev") {
		content {
			includeGroup("net.adriantodt.fabricmc")
		}
	}
	maven("https://maven.jamieswhiteshirt.com/libs-release") {
		content {
			includeGroup("com.jamieswhiteshirt")
		}
	}
	maven("https://jitpack.io")
	maven("https://maven.shedaniel.me/")
	maven("https://maven.terraformersmc.com/")
	mavenLocal()
	mavenCentral()
	exclusiveContent {
		forRepository {
			maven("https://api.modrinth.com/maven") {
				name = "Modrinth"
			}
		}
		filter {
			includeGroup("maven.modrinth")
		}
	}
}

dependencies {
	//to change the versions see the gradle.properties file
	minecraft("com.mojang:minecraft:${project.property("minecraft_version")}")
	implementation("net.fabricmc:fabric-loader:${project.property("loader_version")}")

	// Fabric API. This is technically optional, but you probably want it anyway.
	implementation("net.fabricmc.fabric-api:fabric-api:${project.property("fabric_version")}")

	api(project(":apoli"))
	api(project(":calio"))

	include(project(":apoli"))
	include(project(":calio"))

	api("dev.onyxstudios.cardinal-components-api:cardinal-components-base:${property("cca_version")}")
	api("dev.onyxstudios.cardinal-components-api:cardinal-components-entity:${property("cca_version")}")

	api("me.shedaniel.cloth:cloth-config-fabric:${project.property("clothconfig_version")}") {
		exclude(group = "net.fabricmc.fabric-api")
	}

	implementation("com.terraformersmc:modmenu:${project.property("modmenu_version")}")
	runtimeOnly("maven.modrinth:lithium:mc26.1.2-0.24.1-fabric")

	include(implementation("com.moulberry:mixinconstraints:1.0.8")!!)
}

tasks.processResources {
	inputs.property("version", project.version)

	filesMatching("fabric.mod.json") {
		expand(
			"version" to project.version
		)
	}
}

// ensure that the encoding is set to UTF-8, no matter what the system default is
// this fixes some edge cases with special characters not displaying correctly
// see http://yodaconditions.net/blog/fix-for-java-file-encoding-problems-with-gradle.html
tasks.withType<JavaCompile>().configureEach {
	options.encoding = "UTF-8"
	options.release.set(25)
}

val targetJavaVersion = "25"

java {
	val javaVersion = JavaVersion.toVersion(targetJavaVersion)
	if (JavaVersion.current() < javaVersion) {
		toolchain.languageVersion.set(JavaLanguageVersion.of(targetJavaVersion))
	}

	sourceCompatibility = javaVersion
	targetCompatibility = javaVersion

	// Loom will automatically attach sourcesJar to a RemapSourcesJar task and to the "build" task
	// if it is present.
	// If you remove this line, sources will not be generated.
	withSourcesJar()
}

tasks.jar {
	from("LICENSE")
}

tasks.publish {
	finalizedBy("publishMods")
}

// configure the maven publication
publishing {
	publications {
		create<MavenPublication>("mavenJava") {
			groupId = property("maven_group") as String
			artifactId = (property("archives_base_name") as String)
			version = "${project.property("mod_version")}+${project.property("minecraft_version")}"
			from(components["java"])
		}
	}
	repositories {
		mavenLocal()
		maven {
			name = "macuguita"
			url = uri("https://maven.macuguita.com/releases")

			credentials {
				username = env.MAVEN_USERNAME.orNull()
				password = env.MAVEN_KEY.orNull()
			}
		}
	}
}
