lazy val toModules_jsr_305 = project
	.in(file(".sbt/classpathToModule/jsr_305"))
	.enablePlugins(ClasspathToModulePlugin)
	.settings(
		autoScalaLibrary := false,
		crossPaths := false,
		libraryDependencies += "com.google.code.findbugs" % "jsr305" % "3.0.2",
		Compile / classpathToModuleModuleName := "org.jsr_305",
		Test / classpathToModuleModuleName := "org.jsr_305",
	)

lazy val toModules_jsoup = project
	.in(file(".sbt/classpathToModule/jsoup"))
	.enablePlugins(ClasspathToModulePlugin)
	.dependsOn(toModules_jsr_305 % "modulepath->modulepath")
	.settings(
		autoScalaLibrary := false,
		crossPaths := false,
		libraryDependencies += "org.jsoup" % "jsoup" % "1.15.4",
	)
	.settings(
		TaskKey[Unit]("verify_classpathToModuleModuleInfo") := Def.uncached {
			val actual = (Compile / classpathToModuleModuleInfo).value

			val expectedExports = Vector("org.jsoup", "org.jsoup.helper", "org.jsoup.internal", "org.jsoup.nodes", "org.jsoup.parser", "org.jsoup.safety", "org.jsoup.select")

			val expected = ClasspathToModuleModuleInfo(
				"org.jsoup",
				Option.empty,
				Vector("java.base", "java.xml", "org.jsr_305"),
				expectedExports,
				expectedExports,
				Vector.empty,
				Map.empty,
			)

			if expected != actual then
				sys.error("moduleInfo did not match expected")
		},
	)
