ThisBuild / scalaVersion := "2.13.12"
ThisBuild / organization := "com.fd"
ThisBuild / version := "0.1.0"

lazy val root = (project in file("."))
  .settings(
    name := "fd-payment-api",
    assembly / mainClass := Some("com.fd.payment.Main"),
    assembly / assemblyJarName := "fd-payment-api-assembly.jar",
    libraryDependencies ++= Seq(
      "org.typelevel" %% "cats-effect" % "3.5.4",
      "org.http4s" %% "http4s-ember-server" % "0.23.27",
      "org.http4s" %% "http4s-ember-client" % "0.23.27",
      "org.http4s" %% "http4s-circe" % "0.23.27",
      "org.http4s" %% "http4s-dsl" % "0.23.27",
      "com.comcast" %% "ip4s-core" % "3.5.0",
      "com.softwaremill.sttp.tapir" %% "tapir-core" % "1.10.6",
      "com.softwaremill.sttp.tapir" %% "tapir-http4s-server" % "1.10.6",
      "com.softwaremill.sttp.tapir" %% "tapir-json-circe" % "1.10.6",
      "io.circe" %% "circe-core" % "0.14.7",
      "io.circe" %% "circe-generic" % "0.14.7",
      "io.circe" %% "circe-parser" % "0.14.7",
      "org.apache.kafka" % "kafka-clients" % "3.7.0",
      "org.slf4j" % "slf4j-api" % "2.0.12",
      "ch.qos.logback" % "logback-classic" % "1.5.6",
      "org.scalatest" %% "scalatest" % "3.2.18" % Test
    )
  )

// SonarQube configuration (override via env vars when running `sbt sonarqube`)
sonarProperties ++= Map(
  "sonar.host.url" -> sys.env.getOrElse("SONAR_HOST_URL", "http://localhost:9000"),
  "sonar.login" -> sys.env.getOrElse("SONAR_TOKEN", ""),
  "sonar.projectKey" -> sys.env.getOrElse("SONAR_PROJECT_KEY", "fd-payment-api"),
  "sonar.projectName" -> sys.env.getOrElse("SONAR_PROJECT_NAME", "fd-payment-api")
)


// Scoverage settings
coverageMinimumStmtTotal := 95
coverageMinimumBranchTotal := 95
coverageFailOnMinimum := true
coverageExcludedFiles := ".*Main.scala"

libraryDependencies ++= Seq(
  "io.prometheus" % "simpleclient" % "0.16.0",
  "io.prometheus" % "simpleclient_hotspot" % "0.16.0",
  "io.prometheus" % "simpleclient_common" % "0.16.0"
)

libraryDependencies ++= Seq(
  "com.dimafeng" %% "testcontainers-scala-scalatest" % "0.41.3" % Test,
  "com.dimafeng" %% "testcontainers-scala-kafka" % "0.41.3" % Test
)
