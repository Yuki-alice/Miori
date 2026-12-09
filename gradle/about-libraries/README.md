# Third-party licenses

The About screen reads AboutLibraries snapshots packaged as Compose resources by
`:shared`. The checked-in Android and desktop inputs live in `snapshots/`, and each
platform packages only its own runtime dependencies. No license information is downloaded
by the app.

After changing runtime dependencies, regenerate the snapshots from the root of the repository:

```sh
./gradlew :androidApp:exportLibraryDefinitions :desktopApp:exportLibraryDefinitions
```

Use normal (online) Gradle resolution to refresh: a warm artifact cache alone does not
guarantee a complete POM inventory with `--offline`. Ordinary builds, including offline
builds, package the checked-in snapshots and do not run the exporter. The Android
inventory uses `releaseRuntimeClasspath`; the desktop inventory uses `desktopRuntimeClasspath`.
AboutLibraries itself runs in offline mode and supplements POM metadata with the standard texts
in `config/licenses/`, taken from
[SPDX License List Data v3.26.0](https://github.com/spdx/license-list-data/tree/v3.26.0/json/details).
Review the generated files after refreshing dependencies, especially newly detected license types
or entries whose upstream POM did not contain license metadata. These files describe third-party
dependencies, not the terms of the Miori project.
