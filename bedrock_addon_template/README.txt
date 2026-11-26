# Bedrock Addon Template

Folders for your Bedrock Edition addon development.

## Structure
- **behavior_pack/**: Contains server-side logic (Scripts, Loot Tables, Entities).
  - `scripts/`: Contains your JavaScript/TypeScript code using the Script API.
  - `manifest.json`: Defines the pack and dependencies.
- **resource_pack/**: Contains client-side assets (Textures, Models, Sounds).
  - `manifest.json`: Defines the resource pack.

## How to Install
1. Copy the `behavior_pack` folder to `%localappdata%\Packages\Microsoft.MinecraftUWP_8wekyb3d8bbwe\LocalState\games\com.mojang\development_behavior_packs`
2. Copy the `resource_pack` folder to `%localappdata%\Packages\Microsoft.MinecraftUWP_8wekyb3d8bbwe\LocalState\games\com.mojang\development_resource_packs`
3. Open Minecraft Bedrock -> Create New World -> Behavior Packs / Resource Packs -> Enable your pack.

## Next Steps
- Edit `behavior_pack/scripts/main.js` to add your mod logic.
- Use VS Code with "Minecraft Bedrock Debugger" extension for easier coding.
