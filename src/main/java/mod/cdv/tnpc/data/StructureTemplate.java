package mod.cdv.tnpc.data;

import java.util.Set;

public record StructureTemplate(
        String structureId,
        Set<String> toReplace,
        String loadout,
        float chance
) { }
