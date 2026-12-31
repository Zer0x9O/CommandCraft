# Development setup

Use the project root containing both wrapper launchers. IntelliJ should import it as a Gradle project. Open the terminal with Alt+F12.

| Component | Version | Where to check |
| --- | --- | --- |
| Minecraft Java | 26.4.1 | gradle.properties and fabric.mod.json |
| Java | 25 | Project SDK, Gradle JVM and build.gradle |
| Fabric Loader | 0.20.1 | gradle.properties |
| Fabric API | 0.170.1+26.4.1 | gradle.properties |
| Fabric Loom | 1.20.2 | gradle.properties and build.gradle |
| Gradle | 9.9.4 | gradle/wrapper/gradle-wrapper.properties |
| JUnit Jupiter | 5.13.4 BOM | build.gradle |

## Build files

* `settings.gradle` supplies plugin repositories and the archive base name.
* `gradle.properties` pins dependencies, group and version. Its memory setting applies to Gradle.
* `build.gradle` separates common and client sources, combines both into one mod, expands the version in Fabric metadata and configures JUnit.
* `gradlew`, `gradlew.bat` and `gradle/wrapper/` bootstrap the pinned Gradle distribution. Keep them together.
* `.gitattributes` keeps Unix launchers on LF and the Windows launcher on CRLF. The wrapper JAR stays binary.
* `.gitignore` excludes local IDE state, worlds, caches, reports and builds.

## Reproduce a check

```powershell
# Compare the JDK in the terminal with IntelliJ's Gradle JVM.
java -version
javac -version
.\gradlew.bat --version

# Run just the target inspection and selection regressions.
.\gradlew.bat test --tests "*PracticeFieldTest"

# Generate fresh build artifacts and open the local report.
.\gradlew.bat clean build --stacktrace
Start-Process ".\build\reports\tests\test\index.html"
```

## Troubleshooting

| Symptom | Check |
| --- | --- |
| Java cannot be found | Point JAVA_HOME to the JDK root, reopen IntelliJ and verify the wrapper JVM. |
| Gradle imports the wrong project | Open the directory containing settings.gradle, then reload Gradle. |
| Duplicate mod identifier | Remove extra CommandCraft copies from the development profile. |
| Camera button refuses entry | Use private Creative single player with LAN sharing off. |
| Markers are missing | Open Camera preview, press Home and toggle T once. |
| A target shows an action but nothing moves | T previews orders. Press M for movement, select models, then right click dry ground. |

Use a disposable world for the [manual checks](testing.md). Keep run directories outside Git.
