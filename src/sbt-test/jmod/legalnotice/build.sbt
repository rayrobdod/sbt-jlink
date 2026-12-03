lazy val jmod_legalnotice = project
	.in(file("."))
	.enablePlugins(JmodPlugin)
	.settings(
		autoScalaLibrary := false,
		crossPaths := false,
		Compile / jmod / jmodLegalNotices += Def.uncached {
			val conv = fileConverter.value
			conv.toVirtualFile(((baseDirectory).value / "LICENSE").toPath) -> "LICENSE"
		},
		TaskKey[Unit]("verify_jmod") := Def.uncached {
			import java.nio.file.*
			val conv = fileConverter.value
			val fileToCheck = conv.toPath((Compile / jmod).value)

			val expecting = Files.readString(((baseDirectory).value / "LICENSE").toPath)

			val actual = scala.util.Using.resource(FileSystems.newFileSystem(fileToCheck)): jmodFileSystem =>
				val filename = jmodFileSystem.getPath("legal", "LICENSE")
				Files.readString(filename)

			if expecting != actual then
				sys.error(s"jmod did not copy man page")
		},
	)
