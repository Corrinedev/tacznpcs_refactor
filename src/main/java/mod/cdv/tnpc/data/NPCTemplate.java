package mod.cdv.tnpc.data;

import com.mojang.datafixers.util.Either;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentTable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public record NPCTemplate (
        Set<String> aligned,
        Set<String> opposed,
        List<String> names,
        @Nullable EquipmentTable equipment,
        Either<LootTable, ItemStack[]> helmet,
        Either<LootTable, ItemStack[]> chestPlate,
        Either<LootTable, ItemStack[]> leggings,
        Either<LootTable, ItemStack[]> boots,
        Either<LootTable, ItemStack[]> primary,
        Either<LootTable, ItemStack[]> secondary,
        List<SkinTemplate> texture
) {
    private static final Set<String> EMPTY = Set.of();
    private static final Either<LootTable, ItemStack[]> EMPTY_ITEM = Either.right(new ItemStack[0]);
    public static final SkinTemplate DEFAULT_SKIN = new SkinTemplate("textures/entity/player/wide/steve.png", false);
    public static final NPCTemplate DEFAULT = new NPCTemplate(
            EMPTY,
            EMPTY,
            List.of(),
            null,
            EMPTY_ITEM,
            EMPTY_ITEM,
            EMPTY_ITEM,
            EMPTY_ITEM,
            EMPTY_ITEM,
            EMPTY_ITEM,
            List.of(DEFAULT_SKIN)
    );

    public List<ItemStack> randomEquip(ServerLevel level) {
        ArrayList<ItemStack> items = new ArrayList<>(6);

        addRandom(items, helmet, level);
        addRandom(items, chestPlate, level);
        addRandom(items, leggings, level);
        addRandom(items, boots, level);
        addRandom(items, primary, level);
        addRandom(items, secondary, level);

        return items;
    }

    private static void addRandom(
            List<ItemStack> items,
            Either<LootTable, ItemStack[]> either,
            ServerLevel level
    ) {
        either.ifLeft(table -> {
            ItemStack stack = firstFromTable(table, level);

            if (!stack.isEmpty()) {
                items.add(stack);
            }
        });

        either.ifRight(arr -> {
            if (arr.length > 0) {
                items.add(arr[level.random.nextInt(arr.length)].copy());
            }
        });
    }

    private static ItemStack firstFromTable(LootTable table, ServerLevel level) {
        List<ItemStack> generated =
                table.getRandomItems(
                        new LootParams.Builder(level)
                                .create(LootContextParamSet.builder().build())
                );

        return generated.isEmpty()
                ? ItemStack.EMPTY
                : generated.get(0);
    }

    public record SkinTemplate(
            String texture,
            boolean slim
    ){}
}
