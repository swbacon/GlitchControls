# Glitch Controls (Minecraft 1.21.11 Fabric)

Server-side Fabric mod project. It intercepts the vanilla offhand-swap packet (F) so the player's offhand item is not swapped. It currently displays a temporary actionbar confirmation: F selects Slot 1, Shift+F selects Slot 2 when the server sees the player sneaking.

The datapack ability function calls are intentionally not connected yet; they will be added after confirming the key packet and sneak-state behavior on the actual server.

Built by GitHub Actions using Java 21 and Fabric Loom.
