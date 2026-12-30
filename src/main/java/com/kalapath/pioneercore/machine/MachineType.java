package com.kalapath.pioneercore.machine;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** Decides which recipes a machine block can run. */
public enum MachineType implements StringRepresentable {
    SMELTER, FABRICATOR, ASSEMBLER;

    public static final Codec<MachineType> CODEC = StringRepresentable.fromEnum(MachineType::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
