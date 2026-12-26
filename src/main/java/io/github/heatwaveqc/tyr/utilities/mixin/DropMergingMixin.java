package io.github.heatwaveqc.tyr.utilities.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.utilities.DropMerging;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemEntity.class)
abstract class DropMergingMixin {
    @WrapOperation(method = "mergeWithNeighbours", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private List<ItemEntity> tyr$findNeighbours(Level level, Class<ItemEntity> type, AABB vanilla,
            Predicate<? super ItemEntity> filter, Operation<List<ItemEntity>> original) {
        var box = DropMerging.searchBox(((ItemEntity) (Object) this).getItem(), vanilla);
        return box == null ? List.of() : original.call(level, type, box, filter);
    }
}
