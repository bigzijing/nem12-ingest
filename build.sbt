val scala3Version = "3.10.1"

lazy val root = project
  .in(file("."))
  .settings(
    name := "Flo-nem12",
    version := "0.1.0-SNAPSHOT",

    scalaVersion := scala3Version,

    libraryDependencies += "org.scalameta" %% "munit" % "1.3.6" % Test,

    // Forked JVMs with a deliberately small heap. The brief asks for very large
    // files; capping the heap turns that from a claim into something the test
    // suite demonstrates.
    run / fork := true,
    Test / fork := true,
    run / javaOptions += "-Xmx256m",
    Test / javaOptions += "-Xmx256m",

    scalacOptions ++= Seq(
      "-deprecation",
      "-feature",
      "-unchecked",
      "-Wunused:all",
      "-Wvalue-discard"
    )
  )
