# Lossless measured-field scene packing

This isolated, build-only Godot project uses the pinned 4.8 editor already required by the Android build. It sets Zstandard compression level 19 for 256 KiB blocks in exported field-scene cache files. It never edits tracked original GLBs, terrain data, textures, gameplay, map coordinates or save data; it follows only each current field GLB import remap.

Gradle runs compactMeasuredFields after importExpedition and before bundleExpedition. The tool verifies the complete decompressed RSCC stream, uses a temporary file before replacing a generated file, retains the original when the new container is not smaller, and rejects invalid current remaps or corrupted supported containers. It is idempotent. The runtime uses Godot's normal PackedScene loader, not a new decoder.

The RSCC framing follows the engine's FileAccessCompressed format (magic, mode, block size, uncompressed size, block length table, compressed frames, trailing magic). See https://github.com/godotengine/godot/blob/master/core/io/file_access_compressed.cpp and the documented Godot 4.8 ProjectSettings compression/formats/zstd/compression_level property: https://docs.godotengine.org/en/4.8/classes/class_projectsettings.html.

To verify a storage-only comparison between two exported PCKs, invoke the same pinned editor headless with this project and res://verify.gd, then pass absolute baseline PCK, candidate PCK and minimum bytes to save after --. This independently requires byte-identical decompressed changed field resources. Compare complete pack inventories separately to confirm all unrelated assets remain untouched; verify visible rendering, gestures and return on the exact Android APK before accepting a release.
