# iosApp (Phase 3 Reserved)

This directory is reserved for the native Xcode wrapper (`iosApp.xcodeproj`) in Phase 3.
All `:shared`, `:core:*`, and `:plugin:engine` modules strictly avoid JVM-specific APIs in `commonMain` so iOS targets can be enabled without architectural rewrites.
