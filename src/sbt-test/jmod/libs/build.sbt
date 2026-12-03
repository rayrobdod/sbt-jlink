lazy val jmod_libs = project
	.in(file("."))
	.enablePlugins(JmodPlugin)
	.settings(
		autoScalaLibrary := false,
		crossPaths := false,
		Compile / jmod / jmodLibs ++= Def.uncached {
			val conv = fileConverter.value
			sbt.io.Path.contentOf((Compile / sourceDirectory).value / "native").map: (file, dest) =>
				conv.toVirtualFile(file.toPath) -> dest
		},
		TaskKey[Unit]("verify_jmod") := Def.uncached {
			import java.nio.file.*
			val conv = fileConverter.value
			val fileToCheck = conv.toPath((Compile / jmod).value)

			val expecting = Files.readString(((Compile / sourceDirectory).value / "native" / "lib.o").toPath)

			val actual = scala.util.Using.resource(FileSystems.newFileSystem(fileToCheck)): jmodFileSystem =>
				val filename = jmodFileSystem.getPath("lib", "lib.o")
				Files.readString(filename)

			if expecting != actual then
				sys.error(s"jmod did not copy native lib")
		},
	)
