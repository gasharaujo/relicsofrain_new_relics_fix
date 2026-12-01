# Relics of Rain new relics fix

Version 1.1.0 verifies the bridge with Relics 0.12.13 and OctoLib 0.6.3.3.

Compatibility Mixin/coremod for Minecraft 1.21.1 / NeoForge. It migrates the
Relics 0.10 API references in Relics of Rain 0.3.1 to Relics 0.12.8 without
modifying the original add-on JAR.

The transformer audits and rewrites all 51 add-on classes. The bridge covers
legacy relic definitions, stats, ranks, experience sources, research graphs,
Curios attributes and slots, wearable renderers, renamed registries and target
packets, and the two removed runtime members used by the add-on. Language
aliases migrate `tooltip.relics.*` descriptions to `relics.description.*`.

Build 1.0.2 also keeps dedicated servers from reflectively resolving the
client-only renderer signatures (`PoseStack`) while item registries are being
created. The legacy definition is now invoked through a direct interface
contract. The fix has no maximum versions in its requirements. Every build is
also archived in `meusMods\builds`.

```powershell
.\build.ps1
```

The optional installer only replaces this fix inside the instance's `mods`
directory:

```powershell
.\build.ps1 -Install
```
