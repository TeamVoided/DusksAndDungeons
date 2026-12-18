package org.teamvoided.dusks_and_dungeons.datagen.data.tag

import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider.EntityTypeTagProvider
import net.minecraft.core.HolderLookup
import net.minecraft.tags.EntityTypeTags.CAN_BREATHE_UNDER_WATER
import net.minecraft.world.entity.EntityType
import org.teamvoided.dusks_and_dungeons.data.tags.DnDEntityTypeTags
import org.teamvoided.dusks_and_dungeons.init.DnDEntityTypes
import org.teamvoided.voidlib.devin.FabricOutput
import org.teamvoided.voidlib.devin.FutureProvider

class EntityTypeTagProvider(o: FabricOutput, p: FutureProvider) : EntityTypeTagProvider(o, p) {

    override fun addTags(arg: HolderLookup.Provider) {
        getOrCreateTagBuilder(CAN_BREATHE_UNDER_WATER)
            .add(DnDEntityTypes.SCARECROW)

        getOrCreateTagBuilder(DnDEntityTypeTags.NO_CORN_SLOWDOWN)
            .add(
                EntityType.ARROW,
                EntityType.POTION,
                EntityType.TRIDENT,
                EntityType.WIND_CHARGE,

                EntityType.RABBIT,
                EntityType.FOX,
                EntityType.VEX,
            )
    }

}