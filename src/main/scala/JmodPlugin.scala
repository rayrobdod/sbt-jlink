package name.rayrobdod.sbtJlink

import sbt.*
import sbt.Keys.*
import sbt.util.CacheImplicits.given
import scala.util.Using
import java.nio.file.Path

object JmodPlugin extends AutoPlugin:
	override def requires = sbt.plugins.JvmPlugin
	object autoImport:
		val jmod = taskKey[xsbti.HashedVirtualFileRef]("Produce a jmod artifact")
		val jmodOptions = taskKey[Seq[String]]("Additional options for jmod")

		val jmodTargetPlatform = settingKey[Option[String]]("target platform of the jmod")

		val jmodCmds = taskKey[Seq[(xsbti.HashedVirtualFileRef, String)]]("native commands to include in the jmod")
		val jmodHeaderFiles = taskKey[Seq[(xsbti.HashedVirtualFileRef, String)]]("header files to include in the jmod")
		val jmodLegalNotices = taskKey[Seq[(xsbti.HashedVirtualFileRef, String)]]("legal notices to include in the jmod")
		val jmodLibs = taskKey[Seq[(xsbti.HashedVirtualFileRef, String)]]("native libraries to include in the jmod")
		val jmodManPages = taskKey[Seq[(xsbti.HashedVirtualFileRef, String)]]("man pages to include in the jmod")
	import autoImport.*

	override lazy val globalSettings = Seq(
		jmodOptions := Nil
	)

	extension [A] (values: Seq[A])
		private inline def ifNonEmpty(inline fn: Seq[A] => Unit): Unit =
			if values.nonEmpty then
				fn(values)

	private def cleanAndCopyToDirectory(outDirectory: Path, mappings: Seq[(xsbti.HashedVirtualFileRef, String)], conv: xsbti.FileConverter): Unit =
		locally:
			val reverseds = mappings.groupMap(_._2)(_._1)
			reverseds.foreach: reversed =>
				if reversed._2.lengthIs > 1 then
					sys.error(s"Multiple files with destination ${reversed._1}: ${reversed._2}")

		if java.nio.file.Files.exists(outDirectory) then
			java.nio.file.Files.walkFileTree(
				outDirectory,
				new RecursiveDeleteFileVisitor
			)
		end if

		mappings.foreach: mapping =>
			val fromFile = conv.toPath(mapping._1)
			val toFile = outDirectory / mapping._2
			java.nio.file.Files.createDirectories(toFile.getParent)
			java.nio.file.Files.copy(fromFile, toFile)
	end cleanAndCopyToDirectory

	private def unscopedSettings = Seq(
	)

	private def perScopeSettings(config:sbt.librarymanagement.Configuration) =
		inConfig(config)(Seq(
			jmodTargetPlatform := None,
			jmodCmds := Vector.empty,
			jmodHeaderFiles := Vector.empty,
			jmodLegalNotices := Vector.empty,
			jmodLibs := Vector.empty,
			jmodManPages := Vector.empty,

			jmod / artifact := {
				Defaults.artifactSetting.value
					.withType("jmod")
					.withExtension("jmod")
			},
			jmod / artifactPath := Defaults.artifactPathSetting(jmod / artifact).value,
			jmod / fullClasspath := {
				Seq(Attributed.blank((Compile / packageBin).value))
			},
			jmod := {
				val conv = fileConverter.value
				val stream = (jmod / streams).value
				val logger = stream.log
				val outFile = conv.toPath((jmod / artifactPath).value)

				val args = locally:
					val builder = Vector.newBuilder[String]
					builder += "create"

					(jmod / packageTimestamp).value.foreach: epoch =>
						builder += "--date"
						builder += java.time.format.DateTimeFormatter.ISO_INSTANT.format(java.time.Instant.ofEpochMilli(epoch))

					(jmod / jmodTargetPlatform).value.foreach: platform =>
						builder += "--target-platform"
						builder += platform

					(jmod / jmodCmds).value.ifNonEmpty: mappings =>
						val outdir = (target.value / "jmod" / "cmds").toPath
						cleanAndCopyToDirectory(outdir, mappings, conv)
						builder += "--cmds"
						builder += outdir.toString

					(jmod / jmodHeaderFiles).value.ifNonEmpty: mappings =>
						val outdir = (target.value / "jmod" / "header_files").toPath
						cleanAndCopyToDirectory(outdir, mappings, conv)
						builder += "--header-files"
						builder += outdir.toString

					(jmod / jmodLegalNotices).value.ifNonEmpty: mappings =>
						val outdir = (target.value / "jmod" / "legal_notices").toPath
						cleanAndCopyToDirectory(outdir, mappings, conv)
						builder += "--legal-notices"
						builder += outdir.toString

					(jmod / jmodLibs).value.ifNonEmpty: mappings =>
						val outdir = (target.value / "jmod" / "libs").toPath
						cleanAndCopyToDirectory(outdir, mappings, conv)
						builder += "--libs"
						builder += outdir.toString

					(jmod / jmodManPages).value.ifNonEmpty: mappings =>
						val outdir = (target.value / "jmod" / "man_pages").toPath
						cleanAndCopyToDirectory(outdir, mappings, conv)
						builder += "--man-pages"
						builder += outdir.toString

					(jmod / mainClass).value.foreach: clazz =>
						builder += "--main-class"
						builder += clazz

					builder += "--class-path"
					builder += (jmod / fullClasspath).value.map(avf => conv.toPath(avf.data)).mkString(java.io.File.pathSeparator)

					builder ++= jmodOptions.value

					builder += outFile.toString
					builder.result()
				logger.debug(args.mkString(" "))

				java.nio.file.Files.deleteIfExists(outFile)

				RunTool(
					"jmod",
					args,
					stream,
					"jmod",
				)

				val vf: xsbti.VirtualFile = conv.toVirtualFile(outFile)
				Def.declareOutput(vf)
				vf: xsbti.HashedVirtualFileRef
			}
		))

	override lazy val projectSettings = unscopedSettings ++ perScopeSettings(Compile) ++ perScopeSettings(Test)
