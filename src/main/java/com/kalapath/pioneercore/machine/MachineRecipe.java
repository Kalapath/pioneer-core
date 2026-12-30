package com.kalapath.pioneercore.machine;

import com.kalapath.pioneercore.ModRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/**
 * One production step, loaded from data packs.
 *
 * @param inputs one or two ingredients; ingredient N goes in input slot N
 * @param time   ticks per craft
 * @param power  draw while crafting, in kW
 * @param tier   number of completed milestones needed to unlock it
 */
public record MachineRecipe(MachineType machine, List<SizedIngredient> inputs, ItemStack result, int time, int power, int tier)
        implements Recipe<RecipeInput> {

    /** Every recipe a machine can run, easiest first. Identical on server and client. */
    public static List<RecipeHolder<MachineRecipe>> listFor(Level level, MachineType machine) {
        return level.getRecipeManager().getAllRecipesFor(ModRegistry.MACHINING.get()).stream()
                .filter(holder -> holder.value().machine == machine)
                .sorted(Comparator.<RecipeHolder<MachineRecipe>>comparingInt(holder -> holder.value().tier).thenComparing(RecipeHolder::id))
                .toList();
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        for (int i = 0; i < inputs.size(); i++) {
            if (i >= input.size() || !inputs.get(i).test(input.getItem(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    /** Keeps the recipe out of the vanilla recipe book, which has no category for it. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRegistry.MACHINING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRegistry.MACHINING.get();
    }

    public static class Serializer implements RecipeSerializer<MachineRecipe> {
        private static final MapCodec<MachineRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                MachineType.CODEC.fieldOf("machine").forGetter(MachineRecipe::machine),
                SizedIngredient.FLAT_CODEC.listOf(1, 2).fieldOf("inputs").forGetter(MachineRecipe::inputs),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(MachineRecipe::result),
                ExtraCodecs.POSITIVE_INT.fieldOf("time").forGetter(MachineRecipe::time),
                ExtraCodecs.POSITIVE_INT.fieldOf("power").forGetter(MachineRecipe::power),
                Codec.INT.optionalFieldOf("tier", 0).forGetter(MachineRecipe::tier)
        ).apply(instance, MachineRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> STREAM_CODEC = StreamCodec.composite(
                NeoForgeStreamCodecs.enumCodec(MachineType.class), MachineRecipe::machine,
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), MachineRecipe::inputs,
                ItemStack.STREAM_CODEC, MachineRecipe::result,
                ByteBufCodecs.VAR_INT, MachineRecipe::time,
                ByteBufCodecs.VAR_INT, MachineRecipe::power,
                ByteBufCodecs.VAR_INT, MachineRecipe::tier,
                MachineRecipe::new);

        @Override
        public MapCodec<MachineRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
