### Packed Up 1.1.4
- Packed Up now requires Papyrus instead of SuperMartijn642's Config Library
- Config options now apply without restarting the game or rejoining the world
- Worlds can now have their own config values
- Rows and columns of backpacks are now one size option in the config
- Added previews of backpacks and other options to the config screen
- Backpacks holding more items than their size now get wider before getting extra rows
- Fixed crash when opening a full backpack after lowering its columns in the config

### Packed Up 1.1.3
- Items no longer disappear from backpacks when their rows or columns are lowered in the config
- Improved world saving performance with many backpacks
- Fixed crash when moving backpacks without a saved inventory in or out of other backpacks
- Fixed the open backpack key opening every backpack in the inventory one after another
- Fixed backpack names and icons not being checked on the server
- Fixed mod not loading on Minecraft 1.21.1
- Fixed upgrading a backpack sometimes losing its contents or icon
- Fixed backpack opened from the offhand being able to end up inside itself
- Fixed the bag-in-bag limit refusing valid placements or being exceeded in some cases
- Fixed two backpacks sharing one inventory after a crash
- Fixed most translations not being used for item names and key binds
- Fixed backpack contents being lost when the game crashed while saving

### Packed Up 1.1.2
- Fixed missing comma in Polish language file, breaking Polish translations

### Packed Up 1.1.1
- Added dummy `Container` for backpack slots for other mods to interact with
- Fixed mouse position getting reset to the center of the screen when opening nested backpacks
- Fixed stacks in backpacks being limited to 64

### Packed Up 1.1.0
- Added customizable backpack icon
- Added Chinese translations (thanks to ChaTian!)
- Added Turkish translations (thanks to RuyaSavascisi!)

### Packed Up 1.0.30c
- Fixed all backpack recipes always being enabled

### Packed Up 1.0.30b
- Fixed backpack keybind reopening the backpack when already in a screen
- Data from items inside backpacks will now be upgraded to the current version when first loaded

### Packed Up 1.0.30a
- Pre-1.20.5 backpack data will now be upgrading when opening a backpack

### Packed Up 1.0.30
- Initial release of Packed Up for Minecraft 1.21
