package org.teamvoided.dusks_and_dungeons.item

import com.google.common.collect.ImmutableList
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.food.FoodConstants
import net.minecraft.world.food.FoodProperties
import net.minecraft.world.food.FoodProperties.PossibleEffect
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.ItemLike
import java.util.*

object DnDFoods {

    val GOLDEN_BEETROOT = food(5, 1.6f)
    val MOONBERRIES = food(4, 0.3f)
    val CORN = food(4, 0.6f) // TODO nerf this
    val GLOW_FRUIT = food(4, 0.6f, 2f)

    fun food(nutrition: Int, saturation: Float): FoodProperties {
        return FoodProperties.Builder()
            .nutrition(nutrition)
            .saturationModifier(saturation)
            .build()
    }

    fun food(nutrition: Int, saturation: Float, eatTime: Float): FoodProperties = FoodBuilder()
        .nutrition(nutrition)
        .saturationModifier(saturation)
        .eatSeconds(eatTime)
        .build()

    private class FoodBuilder {
        private var nutrition = 0
        private var saturationModifier = 0f
        private var canAlwaysEat = false
        private var eatSeconds = 1.6f
        private var usingConvertsTo = Optional.empty<ItemStack>()
        private val effects: ImmutableList.Builder<PossibleEffect> = ImmutableList.builder()

        fun nutrition(i: Int): FoodBuilder {
            nutrition = i
            return this
        }

        fun saturationModifier(f: Float): FoodBuilder {
            saturationModifier = f
            return this
        }

        fun alwaysEdible(): FoodBuilder {
            canAlwaysEat = true
            return this
        }

        fun fast(): FoodBuilder {
            eatSeconds = 0.8f
            return this
        }

        //this is the only difference
        fun eatSeconds(f: Float): FoodBuilder {
            eatSeconds = f
            return this
        }

        fun effect(mobEffectInstance: MobEffectInstance, f: Float): FoodBuilder {
            effects.add(PossibleEffect(mobEffectInstance, f))
            return this
        }

        fun usingConvertsTo(itemLike: ItemLike): FoodBuilder {
            usingConvertsTo = Optional.of<ItemStack>(ItemStack(itemLike))
            return this
        }

        fun build(): FoodProperties {
            val f = FoodConstants.saturationByModifier(nutrition, saturationModifier)
            return FoodProperties(
                nutrition,
                f,
                canAlwaysEat,
                eatSeconds,
                usingConvertsTo,
                effects.build()
            )
        }
    }
}