lazy val base = project
	.in(file("Base"))
	.enablePlugins(JmodPlugin, ModulepathPlugin)
	.settings(
		autoScalaLibrary := false,
		crossPaths := false,
		exportToModulepath := true,
	)

lazy val dependent = project
	.in(file("Dependent"))
	.dependsOn(base, base % "modulepath->modulepath")
	.enablePlugins(JlinkPlugin, ModulepathPlugin)
	.settings(
		autoScalaLibrary := false,
		crossPaths := false,
		exportToModulepath := true,
		TaskKey[Unit]("verify_jlink_fullModulepath") := Def.uncached {
			val expected = Seq(
				"base-0.1.0-SNAPSHOT.jmod",
				"dependent-0.1.0-SNAPSHOT-modulepath.jar",
			)
			val modules = (Compile / jlink / fullModulepath).value
			val actual = modules.map(_.data.name)

			if expected != actual then
				sys.error(modules.mkString("fullModulepath did not match expected:\n  ", "\n  ", ""))
		},
		TaskKey[Unit]("verify_jlink_jlinkLaunchers") := Def.uncached {
			val expected = Seq(
				JlinkLauncher("Main", "main", Some("main.Main"))
			)
			val actual = (Compile / jlink / jlinkLaunchers).value

			if expected != actual then
				sys.error(actual.mkString("jlinkLaunchers did not match expected:\n  ", "\n  ", ""))
		},
		TaskKey[Unit]("verify_jlink") := Def.uncached {
			val _ = (Compile / jlink).value

			def fileContains(subpath: String, expecting: String): Unit =
				val file = (Compile / jlink / target).value / subpath
				val contents = java.nio.file.Files.readString(file.toPath)
				if ! contents.contains(expecting) then
					sys.error(s"`$subpath` contents:\n$contents")

			fileContains("release", "MODULES=\"java.base lib main\"")
			fileContains("bin/Main", " -m main/main.Main ")
			if Option(System.getProperty("os.name")).map(_.contains("Windows")).getOrElse(false) then
				fileContains("bin/Main.bat", " -m main/main.Main ")
		},
	)
