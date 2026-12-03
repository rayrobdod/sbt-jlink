lazy val jmod_manpage = project
	.in(file("."))
	.enablePlugins(JmodPlugin)
	.settings(
		autoScalaLibrary := false,
		crossPaths := false,
		Compile / jmod / jmodManPages ++= Def.uncached {
			val conv = fileConverter.value
			sbt.io.Path.contentOf((Compile / sourceDirectory).value / "man").map: (file, dest) =>
				conv.toVirtualFile(file.toPath) -> dest
		},
		TaskKey[Unit]("verify_jmod") := Def.uncached {
			import java.nio.file.*
			val conv = fileConverter.value
			val fileToCheck = conv.toPath((Compile / jmod).value)

			val expecting = Files.readString(((Compile / sourceDirectory).value / "man" / "example.1").toPath)

			val actual = scala.util.Using.resource(FileSystems.newFileSystem(fileToCheck)): jmodFileSystem =>
				val filename = jmodFileSystem.getPath("man", "example.1")
				Files.readString(filename)

			if expecting != actual then
				sys.error(s"jmod did not copy man page")
		},
	)
