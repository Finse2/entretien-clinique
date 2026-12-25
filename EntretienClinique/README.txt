ENTRETIEN CLINIQUE / SUIVI
========================

This folder contains the full project and all platform variants.

Windows/
  EntretienClinique.exe       Windows x64 launcher (Java 17+ required)
  EntretienClinique.jar       Swing application (Java 17+)
  EntretienClinique.java      Java source
  BuildJar.java               Build utility
  build-portable.ps1          Builds a Windows folder with its own Java runtime
  build-launcher.sh           Rebuilds the executable on Linux x86-64
  launcher/                   Source and tests for the Windows launcher
  README.txt                  Details and build instructions
  On a supported Windows computer: double-click EntretienClinique.exe.
  Or run: java -jar EntretienClinique.jar
  The executable is unsigned.

iPad/
  EntretienClinique.swiftpm   Native Swift Playground project (iPadOS 16+)
  EntretienClinique-iPad.html  Offline HTML alternative
  LISEZ-MOI.txt                Instructions in French

  On iPad, unzip this archive in Files, open Swift Playground, then browse
  to the .swiftpm project and press Run. A separately installable native
  IPA would require an Apple build environment and signing; no signed IPA
  is included. The HTML file must be opened in an HTML viewer that supports
  JavaScript; iPadOS Files previews may restrict scripting.

HomeScreen-PWA/
  Static PWA with manifest, service worker, and app icons. This is ready for
  private HTTPS hosting and Home Screen setup; it has not been hosted.
  Follow README.txt in that folder.

Tests/
  HTML simulated-DOM test script and fixtures.
  Run from the Tests folder with Node.js, using run-html-tests.sh.
  Java self-test: java -jar Windows/EntretienClinique.jar --self-test.

PRIVACY & VERIFICATION
  No clinical patient record was included. The apps do not implement
  automatic persistence or submission of entered clinical information.
  Copied content can remain in the system clipboard after reset.
  Windows PE structure, embedded JAR and simulated launcher tests passed.
  HTML form logic was tested with a mock DOM; the native iPad project and
  PWA have not been built/launched on a physical iPad in this environment.
