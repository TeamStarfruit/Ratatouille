package org.forsteri.ratatouille.ponder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.forsteri.ratatouille.content.irrigation_tower.IrrigationTowerBlockEntity;
import org.forsteri.ratatouille.entry.CRFluids;
import vectorwing.farmersdelight.common.block.RichSoilFarmlandBlock;
import vectorwing.farmersdelight.common.registry.ModBlocks;

public class IrrigationTowerScene {
    public IrrigationTowerScene() {
    }


    public static void irrigationTower(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("irrigation_tower", "Improving farmland with the Irrigation Tower");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);

        scene.idle(5);
        BlockPos towerPos = util.grid().at(2, 1, 2);
        scene.world().showSection(util.select().fromTo(towerPos, towerPos), Direction.DOWN);

        scene.overlay().showText(74)
                .text("Irrigation Towers maintain optimal moisture levels for farmland within their range")
                .placeNearTarget()
                .attachKeyFrame()
                .pointAt(util.vector().topOf(towerPos));
        scene.idle(84);

        scene.overlay().showText(47)
                .text("The tank can be filled with Water...")
                .placeNearTarget()
                .attachKeyFrame()
                .pointAt(util.vector().topOf(towerPos));
        scene.world().setBlock(towerPos.below().west(), Blocks.FARMLAND.defaultBlockState(), true);
        scene.world().setBlock(towerPos.below().south(), Blocks.FARMLAND.defaultBlockState(), true);
        scene.world().setBlock(towerPos.below().east(), Blocks.FARMLAND.defaultBlockState(), true);
        scene.world().setBlock(towerPos.below().north(), Blocks.FARMLAND.defaultBlockState(), true);
        scene.idle(10);
        scene.overlay().showControls(util.vector().blockSurface(towerPos, Direction.UP), Pointing.DOWN, 60).rightClick().withItem(new ItemStack(Items.WATER_BUCKET)).rightClick();
        scene.world().modifyBlockEntity(towerPos, IrrigationTowerBlockEntity.class, (be) -> {be.getTankInventory().fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);});
        scene.idle(60);
        scene.world().setBlock(towerPos.below().north(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7), false);
        scene.idle(10);
        scene.world().setBlock(towerPos.below().west(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7), false);
        scene.idle(20);
        scene.world().setBlock(towerPos.below().south(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7), false);
        scene.idle(5);
        scene.world().setBlock(towerPos.below().east(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7), false);
        scene.idle(50);

        scene.overlay().showText(27)
                .text("...or with Compost Tea")
                .placeNearTarget()
                .attachKeyFrame()
                .pointAt(util.vector().topOf(towerPos));
        scene.world().modifyBlockEntity(towerPos, IrrigationTowerBlockEntity.class, (be) -> {
            be.getTankInventory().drain(1000, IFluidHandler.FluidAction.EXECUTE);
        });
        scene.idle(20);

        scene.overlay().showControls(util.vector().blockSurface(towerPos, Direction.UP), Pointing.DOWN, 60).rightClick().withItem(new ItemStack(CRFluids.COMPOST_TEA.getBucket().get())).rightClick();
        scene.world().modifyBlockEntity(towerPos, IrrigationTowerBlockEntity.class, (be) -> {
            be.getTankInventory().fill(new FluidStack(CRFluids.COMPOST_TEA.get(), 1000), IFluidHandler.FluidAction.EXECUTE);
        });
        scene.idle(30);

        scene.overlay().showText(74)
                .text("Tea will slowly convert the surrounding farmland into Rich Soil Farmland")
                .placeNearTarget()
                .attachKeyFrame()
                .pointAt(util.vector().topOf(towerPos));
        scene.idle(60);

        scene.world().setBlock(towerPos.below().north(), ModBlocks.RICH_SOIL_FARMLAND.get().defaultBlockState().setValue(RichSoilFarmlandBlock.MOISTURE, 7), false);
        scene.idle(10);
        scene.world().setBlock(towerPos.below().west(), ModBlocks.RICH_SOIL_FARMLAND.get().defaultBlockState().setValue(RichSoilFarmlandBlock.MOISTURE, 7), false);
        scene.idle(20);
        scene.world().setBlock(towerPos.below().south(), ModBlocks.RICH_SOIL_FARMLAND.get().defaultBlockState().setValue(RichSoilFarmlandBlock.MOISTURE, 7), false);
        scene.idle(5);
        scene.world().setBlock(towerPos.below().east(), ModBlocks.RICH_SOIL_FARMLAND.get().defaultBlockState().setValue(RichSoilFarmlandBlock.MOISTURE, 7), false);
    }
}
