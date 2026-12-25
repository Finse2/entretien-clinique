// swift-tools-version: 5.7
import PackageDescription
import AppleProductTypes

let package = Package(
    name: "EntretienClinique",
    platforms: [.iOS("16.0")],
    products: [
        .iOSApplication(
            name: "Entretien clinique",
            targets: ["AppModule"],
            bundleIdentifier: "org.entretienclinique.local",
            displayVersion: "1.0",
            bundleVersion: "1",
            appIcon: .placeholder(icon: .pencil),
            accentColor: .presetColor(.green),
            supportedDeviceFamilies: [.pad],
            supportedInterfaceOrientations: [
                .portrait, .landscapeRight, .landscapeLeft,
                .portraitUpsideDown(.when(deviceFamilies: [.pad]))
            ]
        )
    ],
    targets: [.executableTarget(name: "AppModule", path: ".")]
)
