package com.kalapath.pioneercore.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/** Milestone progress, shared by everyone in the world. */
public class FactoryProgress extends SavedData {
    private static final Factory<FactoryProgress> FACTORY = new Factory<>(FactoryProgress::new, FactoryProgress::load);

    /** Completed milestones, which is also the highest unlocked recipe tier. */
    private int tier;
    /** Items delivered so far, one entry per goal of the current milestone. */
    private int[] delivered = new int[Milestone.ALL.getFirst().goals().size()];

    public static FactoryProgress get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "pioneercore_progress");
    }

    private static FactoryProgress load(CompoundTag tag, HolderLookup.Provider registries) {
        FactoryProgress progress = new FactoryProgress();
        progress.setTier(tag.getInt("tier"));
        int[] saved = tag.getIntArray("delivered");
        System.arraycopy(saved, 0, progress.delivered, 0, Math.min(saved.length, progress.delivered.length));
        return progress;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("tier", tier);
        tag.putIntArray("delivered", delivered);
        return tag;
    }

    public int tier() {
        return tier;
    }

    public void setTier(int tier) {
        this.tier = Math.clamp(tier, 0, Milestone.ALL.size());
        delivered = new int[finished() ? 0 : current().goals().size()];
        setDirty();
    }

    private boolean finished() {
        return tier >= Milestone.ALL.size();
    }

    private Milestone current() {
        return Milestone.ALL.get(tier);
    }

    /** Counts a stack towards the current milestone and returns how many items were used. The stack is not modified. */
    public int deliver(ServerLevel level, BlockPos terminal, ItemStack stack, boolean simulate) {
        if (finished() || stack.isEmpty()) {
            return 0;
        }
        List<Milestone.Goal> goals = current().goals();
        for (int i = 0; i < goals.size(); i++) {
            if (stack.is(goals.get(i).item().get())) {
                int accepted = Math.min(stack.getCount(), goals.get(i).count() - delivered[i]);
                if (!simulate && accepted > 0) {
                    delivered[i] += accepted;
                    setDirty();
                    completeIfDone(level, terminal);
                }
                return accepted;
            }
        }
        return 0;
    }

    private void completeIfDone(ServerLevel level, BlockPos terminal) {
        Milestone milestone = current();
        for (int i = 0; i < delivered.length; i++) {
            if (delivered[i] < milestone.goals().get(i).count()) {
                return;
            }
        }
        setTier(tier + 1);
        level.getServer().getPlayerList().broadcastSystemMessage(
                Component.translatable("message.pioneercore.milestone_done", milestone.title(), milestone.reward()).withStyle(ChatFormatting.GOLD), false);
        level.playSound(null, terminal, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.FIREWORK, terminal.getX() + 0.5, terminal.getY() + 1.2, terminal.getZ() + 0.5, 80, 0.3, 0.3, 0.3, 0.2);
    }

    /** One line, for the action bar. */
    public Component summary() {
        if (finished()) {
            return Component.translatable("message.pioneercore.all_done");
        }
        MutableComponent text = Component.empty().append(current().title());
        for (int i = 0; i < delivered.length; i++) {
            text.append(i == 0 ? ": " : ", ").append(goalLine(i));
        }
        return text;
    }

    /** Full overview, for chat. */
    public List<Component> report() {
        List<Component> lines = new ArrayList<>();
        if (finished()) {
            lines.add(Component.translatable("message.pioneercore.all_done").withStyle(ChatFormatting.GOLD));
            return lines;
        }
        lines.add(Component.translatable("message.pioneercore.milestone", tier + 1, Milestone.ALL.size(), current().title()).withStyle(ChatFormatting.GOLD));
        for (int i = 0; i < delivered.length; i++) {
            boolean done = delivered[i] >= current().goals().get(i).count();
            lines.add(Component.literal(done ? " ✔ " : " • ").append(goalLine(i)).withStyle(done ? ChatFormatting.GREEN : ChatFormatting.WHITE));
        }
        lines.add(Component.translatable("message.pioneercore.reward", current().reward()).withStyle(ChatFormatting.GRAY));
        return lines;
    }

    private Component goalLine(int index) {
        Milestone.Goal goal = current().goals().get(index);
        return Component.translatable("message.pioneercore.goal", goal.item().get().getDescription(), delivered[index], goal.count());
    }
}
