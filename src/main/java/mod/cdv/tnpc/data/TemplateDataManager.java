package mod.cdv.tnpc.data;

import com.google.gson.*;
import com.mojang.datafixers.util.Either;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.FireMode;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentTable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import org.checkerframework.checker.units.qual.A;

import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

public final class TemplateDataManager {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final HashMap<String, NPCTemplate> TEMPLATES = new HashMap<>();
    public static final HashMap<String, Set<EntityType<?>>> FACTIONS = new HashMap<>();
    public static final HashMap<String, ArrayList<StructureTemplate>> STRUCTURES = new HashMap<>();
    public static final String DEFAULT_FACTIONS = """
            {
                "players": ["minecraft:player"],
                "villagers": ["minecraft:villager", "minecraft:wandering_trader", "minecraft:iron_golem"],
                "illagers": ["minecraft:pillager", "minecraft:evoker", "minecraft:vindicator", "minecraft:illusioner", "minecraft:ravager", "minecraft:vex"]
            }
            """;
    public static final String DEFAULT_LOADOUTS = """
            {
              "illagers": {
                "aligned": [
                  "illagers",
                  "monster"
                ],
                "opposed": [
                  "villagers"
                ],
                "equipment": {
                  "table": "tacznpcs:npc/illager",
                  "dropChances": {
                    "mainhand": 1,
                    "head": 0.2,
                    "chest": 0.2,
                    "legs": 0.2,
                    "feet": 0.2
                  }
                },
                "skin": [
                  {"id": "tacznpcs:entity/illager1.png"},
                  {"id": "tacznpcs:entity/illager1.png"},
                  {"id": "tacznpcs:entity/illager1.png"},
                  {"id": "tacznpcs:entity/illager2.png"}
                ]
              },
              "villagers": {
                "aligned": [
                  "villagers"
                ],
                "opposed": [
                  "illagers",
                  "monster"
                ],
                "equipment": {
                  "table": "tacznpcs:npc/villager",
                  "dropChances": {
                    "mainhand": 1,
                    "head": 0.2,
                    "chest": 0.2,
                    "legs": 0.2,
                    "feet": 0.2
                  }
                },
                "skin": [
                  {"id": "tacznpcs:entity/villager2.png"},
                  {"id": "tacznpcs:entity/villager2.png"},
                  {"id": "tacznpcs:entity/villager2.png"},
                  {"id": "tacznpcs:entity/villager1.png"}
                ]
              },
              "default": {
                "primary": "%tacz:glock_17",
                "skin": {"id": "tacznpcs:entity/default.png"},
                "opposed": [
                  "monster"
                ]
              }
            }
            """;
    public static final String DEFAULT_STRUCTURES = """
            {
             "minecraft:pillager_outpost": [
               {
                 "entities": [
                   "minecraft:pillager"
                 ],
                 "loadout": "illagers",
                 "chance": 0.25
               }
             ],
             "minecraft:mansion": [
               {
                 "entities": [
                   "minecraft:pillager",
                   "minecraft:vindicator"
                 ],
                 "loadout": "illagers",
                 "chance": 0.25
               }
             ],
             "minecraft:village_plains": [
               {
                 "entities": [
                   "minecraft:villager"
                 ],
                 "loadout": "villagers",
                 "chance": 0.05
               },
               {
                 "entities": [
                   "minecraft:iron_golem"
                 ],
                 "loadout": "villagers",
                 "chance": 0.5
               }
             ],
             "minecraft:village_taiga": [
               {
                 "entities": [
                   "minecraft:villager"
                 ],
                 "loadout": "villagers",
                 "chance": 0.05
               },
               {
                 "entities": [
                   "minecraft:iron_golem"
                 ],
                 "loadout": "villagers",
                 "chance": 0.5
               }
             ],
             "minecraft:village_savanna": [
               {
                 "entities": [
                   "minecraft:villager"
                 ],
                 "loadout": "villagers",
                 "chance": 0.05
               },
               {
                 "entities": [
                   "minecraft:iron_golem"
                 ],
                 "loadout": "villagers",
                 "chance": 0.5
               }
             ],
             "minecraft:village_desert": [
               {
                 "entities": [
                   "minecraft:villager"
                 ],
                 "loadout": "villagers",
                 "chance": 0.05
               },
               {
                 "entities": [
                   "minecraft:iron_golem"
                 ],
                 "loadout": "villagers",
                 "chance": 0.5
               }
             ]
            }
            """;

    public static final Set<String> EMPTY = Set.of();
    public static final ItemStack[] EMPTY_ITEM = new ItemStack[0];
    public static final Set<EntityType<?>> EMPTY_ENTITY = Set.of();

    public static void init(MinecraftServer server) {
        TEMPLATES.clear();
        FACTIONS.clear();
        STRUCTURES.clear();
        Path loadoutPath = server.getServerDirectory().resolve("config").resolve("tacznpc_loadouts.json");
        Path factionsPath = server.getServerDirectory().resolve("config").resolve("tacznpc_factions.json");
        Path structuresPath = server.getServerDirectory().resolve("config").resolve("tacznpc_structures.json");
        TEMPLATES.put("default", NPCTemplate.DEFAULT);
        try {
            if(Files.notExists(loadoutPath)) {
                Files.createFile(loadoutPath);
                Files.writeString(loadoutPath, DEFAULT_LOADOUTS);
            } else {
                if (Files.readString(loadoutPath).isEmpty()) {
                    Files.writeString(loadoutPath, DEFAULT_LOADOUTS);
                }
            }
            if(Files.notExists(factionsPath)) {
                Files.createFile(factionsPath);
                Files.writeString(factionsPath, DEFAULT_FACTIONS);
            } else {
                if (Files.readString(factionsPath).isEmpty()) {
                    Files.writeString(factionsPath, DEFAULT_FACTIONS);
                }
            }
            if(Files.notExists(structuresPath)) {
                Files.createFile(structuresPath);
                Files.writeString(structuresPath, DEFAULT_STRUCTURES);
            } else {
                if (Files.readString(structuresPath).isEmpty()) {
                    Files.writeString(structuresPath, DEFAULT_STRUCTURES);
                }
            }
            TEMPLATES.putAll(loadTemplates(server, loadoutPath));
            FACTIONS.putAll(loadFactions(factionsPath));
            STRUCTURES.putAll(loadStructures(structuresPath));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static Map<String, ArrayList<StructureTemplate>> loadStructures(Path structuresPath) throws FileNotFoundException {
        JsonObject root = GSON.fromJson(new FileReader(structuresPath.toFile()), JsonObject.class);
        if(root == null) {
            throw new TemplateException("no JsonObject present in tacznpc_structures.json!");
        }
        HashMap<String, ArrayList<StructureTemplate>> structures = new HashMap<>();

        for (String key : root.keySet()) {
            if(root.get(key) instanceof JsonArray arr) {
                for (JsonElement jsonElement : arr) {
                    if(jsonElement instanceof JsonObject obj) {
                        structures.computeIfAbsent(key, k -> new ArrayList<>()).add(new StructureTemplate(
                                key,
                                obj.getAsJsonArray("entities").asList().stream().map(JsonElement::getAsString).collect(Collectors.toSet()),
                                obj.get("loadout").getAsString(),
                                obj.get("chance").getAsFloat()
                        ));
                    }
                }
            }
        }

        return structures;
    }

    public static HashMap<String, Set<EntityType<?>>> loadFactions(Path pathToDef) throws IOException {
        JsonObject root = GSON.fromJson(new FileReader(pathToDef.toFile()), JsonObject.class);
        if(root == null) {
            throw new TemplateException("no JsonObject present in tacznpc_factions.json!");
        }
        HashMap<String, Set<EntityType<?>>> factions = new HashMap<>();

        root.asMap().forEach((str, element) -> {
            if(element instanceof JsonArray arr) {
                factions.put(str,
                        arr.asList().stream().map(e ->
                                EntityType.byString(e.getAsString()).orElseThrow(()-> new TemplateException("Invalid EntityType in faction %s! id: %s".formatted(str, e)))
                        ).collect(Collectors.toSet())
                );
            } else {
                throw new TemplateException("non-JsonArray found in factions config!");
            }
        });

        return factions;
    }

    public static HashMap<String, NPCTemplate> loadTemplates(MinecraftServer server, Path pathToDef) throws IOException {
        JsonObject root = GSON.fromJson(new FileReader(pathToDef.toFile()), JsonObject.class);
        if(root == null) {
            throw new TemplateException("no JsonObject present in tacznpc_loadouts.json!");
        }
        HashMap<String , NPCTemplate> templates = new HashMap<>();

        root.asMap().forEach((str, e) -> {
            if(e instanceof JsonObject obj) {
                Set<String> aligned = obj.has("aligned") ? obj.getAsJsonArray("aligned").asList().stream().map(JsonElement::getAsString).collect(Collectors.toSet()) : EMPTY;
                Set<String> opposed = obj.has("opposed") ? obj.getAsJsonArray("opposed").asList().stream().map(JsonElement::getAsString).collect(Collectors.toSet()) : EMPTY;
                List<String> names = obj.has("names") ? obj.getAsJsonArray("names").asList().stream().map(JsonElement::getAsString).toList() : List.of();

                EquipmentTable equipmentTable = null;
                if(obj.has("equipment")) {
                    var eObj = obj.getAsJsonObject("equipment");
                    ResourceKey<LootTable> lootTable = eObj.has("table") ? ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(eObj.get("table").getAsString())) : BuiltInLootTables.EMPTY;
                    Map<EquipmentSlot, Float> dropChances;
                    if(eObj.has("dropChances")) {
                        dropChances = eObj.getAsJsonObject("dropChances").entrySet().stream().collect(Collectors.toMap(
                                key -> EquipmentSlot.byName(key.getKey().toLowerCase(Locale.ROOT)),
                                value -> value.getValue().getAsFloat()
                        ));
                    } else {
                        dropChances = Map.of(
                                EquipmentSlot.MAINHAND, 0.1f,
                                EquipmentSlot.OFFHAND, 0.1f,
                                EquipmentSlot.HEAD, 0.1f,
                                EquipmentSlot.CHEST, 0.1f,
                                EquipmentSlot.LEGS, 0.1f,
                                EquipmentSlot.FEET, 0.1f
                        );
                    }
                    equipmentTable = new EquipmentTable(lootTable, dropChances);
                }

                Either<LootTable, ItemStack[]> helmet = obj.has("helmet") ? getItemEntry(server, obj.get("helmet").getAsString()) : Either.right(EMPTY_ITEM);
                Either<LootTable, ItemStack[]> chestplate = obj.has("chestplate") ? getItemEntry(server, obj.get("chestplate").getAsString()) : Either.right(EMPTY_ITEM);
                Either<LootTable, ItemStack[]> leggings = obj.has("leggings") ? getItemEntry(server, obj.get("leggings").getAsString()) : Either.right(EMPTY_ITEM);
                Either<LootTable, ItemStack[]> boots = obj.has("boots") ? getItemEntry(server, obj.get("boots").getAsString()) : Either.right(EMPTY_ITEM);
                Either<LootTable, ItemStack[]> primary = obj.has("primary") ? getItemEntry(server, obj.get("primary").getAsString()) : Either.right(EMPTY_ITEM);
                Either<LootTable, ItemStack[]> secondary = obj.has("secondary") ? getItemEntry(server, obj.get("secondary").getAsString()) : Either.right(EMPTY_ITEM);
                List<NPCTemplate.SkinTemplate> texture;
                if(obj.has("skin")) {
                    if (obj.get("skin") instanceof JsonArray texArr) {
                        texture = new ArrayList<>(texArr.asList().stream().map(
                                em -> {
                                    var o = em.getAsJsonObject();
                                    return new NPCTemplate.SkinTemplate(o.get("id").getAsString(), o.has("slim") && o.get("slim").getAsBoolean());
                                }
                        ).toList());
                    } else if (obj.get("skin") instanceof JsonObject texObj) {
                        texture = List.of(new NPCTemplate.SkinTemplate(texObj.get("id").getAsString(), texObj.has("slim") && texObj.get("slim").getAsBoolean()));
                    } else {
                        texture = List.of(NPCTemplate.DEFAULT_SKIN);
                    }
                } else {
                    texture = List.of(NPCTemplate.DEFAULT_SKIN);
                }

                templates.put(str, new NPCTemplate(
                        aligned,
                        opposed,
                        names,
                        equipmentTable,
                        helmet,
                        chestplate,
                        leggings,
                        boots,
                        primary,
                        secondary,
                        texture
                ));
            } else {
                throw new TemplateException("non-JsonObject found in loadout config!");
            }
        });

        return templates;
    }

    public static Either<LootTable, ItemStack[]> getItemEntry(MinecraftServer server, String e) {
        if(e.startsWith("%")) {
            e = e.substring(1);
            return Either.right(new ItemStack[]{GunItemBuilder.create().setFireMode(FireMode.SEMI).setId(ResourceLocation.parse(e)).build(server.registryAccess())});
        } else if(e.startsWith("$")) {
            e = e.substring(1);
            ResourceKey<LootTable> tableKey = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(e));
            LootTable lootTable = server.reloadableRegistries().getLootTable(tableKey);
            return Either.left(lootTable);
        } else if (e.startsWith("#")) {
            e = e.substring(1);
            ResourceLocation tagLocation = ResourceLocation.parse(e);
            TagKey<Item> myItemTagKey = TagKey.create(Registries.ITEM, tagLocation);

            HolderLookup.RegistryLookup<Item> itemLookup = server.registryAccess().lookupOrThrow(Registries.ITEM);
            Optional<HolderSet.Named<Item>> optionalTag = itemLookup.get(myItemTagKey);

            ArrayList<ItemStack> items = new ArrayList<>();
            if (optionalTag.isPresent()) {
                HolderSet.Named<Item> tagHolders = optionalTag.get();
                for (Holder<Item> itemHolder : tagHolders) {
                    items.add(itemHolder.value().getDefaultInstance());
                }
            }
            return Either.right(items.toArray(ItemStack[]::new));
        } else {
            var ireg = server.registryAccess().registry(Registries.ITEM).get();
            return Either.right(new ItemStack[]{ireg.get(ResourceLocation.parse(e)).getDefaultInstance()});
        }
    }
}
