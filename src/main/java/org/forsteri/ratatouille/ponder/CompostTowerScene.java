package org.forsteri.ratatouille.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.forsteri.ratatouille.content.compost_tower.CompostTowerBlock;
import org.forsteri.ratatouille.content.compost_tower.CompostTowerBlockEntity;
import org.forsteri.ratatouille.entry.CRBlocks;
import org.forsteri.ratatouille.entry.CRFluids;
import org.forsteri.ratatouille.entry.CRItems;

public class CompostTowerScene {
    public CompostTowerScene() {
    }

    public static void tower(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("compost_tower", "Efficient Composting with the Compost Tower");
        scene.configureBasePlate(0, 0, 7);
        scene.setSceneOffsetY(-1);
        scene.scaleSceneView(.9f);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.world().showSection(util.select().fromTo(7, 0, 0, 7, 1, 2), Direction.UP);
        scene.world().showSection(util.select().fromTo(0, 1, 7, 0, 1, 7), Direction.UP);
        scene.idle(5);

        Selection burners = util.select().fromTo(3, 1, 3, 4, 1, 4);
        BlockPos origin = util.grid().at(3, 2, 3);
        Selection layer1 = util.select().fromTo(3, 2, 3, 4, 2, 4);
        Selection layer2 = util.select().fromTo(3, 3, 3, 4, 3, 4);
        Selection layer3 = util.select().fromTo(3, 4, 3, 4, 4, 4);
        Selection inputSource = util.select().fromTo(5, 1, 2, 6, 1, 2);

        BlockState towerState = CRBlocks.COMPOST_TOWER_BLOCK.getDefaultState()
                .setValue(CompostTowerBlock.IS_2x2, true);
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 2; z++) {
                    BlockPos pos = origin.offset(x, y, z);
                    scene.world().setBlock(pos, towerState, false);
                    scene.world().modifyBlockEntity(pos, CompostTowerBlockEntity.class, be -> {
                        be.setWidth(2);
                        be.setHeight(1);
                        be.setController(origin);
                    });
                }
            }
        }

        scene.world().showSection(burners, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(layer1, Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(54)
                .attachKeyFrame()
                .text("The Compost Tower requires sufficient Heat to run")
                .pointAt(util.vector().centerOf(util.grid().at(3, 1, 3)))
                .placeNearTarget();
        scene.idle(64);

        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, layer1, layerBox(origin, 0), 70);
        scene.overlay().showText(60)
                .attachKeyFrame()
                .text("Compost Tower Size grows with its width and height")
                .pointAt(util.vector().centerOf(origin))
                .placeNearTarget();
        scene.idle(70);

        scene.idle(5);
        scene.overlay().showText(54)
                .attachKeyFrame()
                .text("With sufficient Heat, Size, and a stocked inventory...")
                .pointAt(util.vector().centerOf(origin))
                .placeNearTarget();
        scene.idle(70);

        scene.world().showSection(inputSource, Direction.DOWN);
        scene.world().showSection(util.select().fromTo(4, 1, 0, 4, 2, 2), Direction.DOWN);
        scene.overlay().showText(40)
                .attachKeyFrame()
                .text("...It can efficiently compost organic waste!")
                .pointAt(util.vector().centerOf(origin))
                .placeNearTarget();

        BlockPos inputPos = util.grid().at(4, 1, 2);
        ItemStack compost = new ItemStack(CRItems.COMPOST_MASS.get(), 64);
        scene.world().createItemOnBelt(util.grid().at(4, 1, 1), Direction.NORTH, compost);
        scene.idle(12);
        scene.world().modifyBlockEntity(origin, CompostTowerBlockEntity.class, be -> be.inputInventory.insertItem(0, compost.copy(), false));
        scene.world().removeItemsFromBelt(inputPos);
        scene.world().flapFunnel(inputPos.above(), false);
        scene.idle(58);

        fillTower(scene, origin, 1);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT, "residue", layerBox(origin, 0), 160);
        scene.overlay().showText(60)
                .attachKeyFrame()
                .text("Each layer outputs one fixed fluid, ordered by density")
                .pointAt(util.vector().centerOf(origin))
                .placeNearTarget();
        scene.idle(80);
        scene.overlay().showText(60)
                .text("The densest liquid, Compost Residue, outputs from the bottom")
                .pointAt(util.vector().centerOf(origin))
                .placeNearTarget();
        scene.idle(90);

        scene.world().showSection(layer2, Direction.UP);
        fillTower(scene, origin, 2);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT, "tea", layerBox(origin, 1), 70);
        scene.overlay().showText(60)
                .attachKeyFrame()
                .text("At two blocks tall, Compost Tea outputs above it")
                .pointAt(util.vector().centerOf(origin.above()))
                .placeNearTarget();
        scene.idle(100);

        scene.world().showSection(layer3, Direction.UP);
        fillTower(scene, origin, 3);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT, "gas", layerBox(origin, 2), 104);
        scene.overlay().showText(94)
                .attachKeyFrame()
                .text("Biogas is lighter than air, so a taller tower outputs it from the top")
                .pointAt(util.vector().centerOf(origin.above(2)))
                .placeNearTarget();
        scene.idle(104);

        scene.overlay().showText(100)
                .attachKeyFrame()
                .text("Use Goggles to monitor the current Compost Tower level and which fluid this height outputs")
                .pointAt(util.vector().centerOf(origin.above()))
                .placeNearTarget();
        scene.idle(110);
    }

    private static AABB layerBox(BlockPos origin, int layer) {
        return new AABB(origin.getX(), origin.getY() + layer, origin.getZ(),
                origin.getX() + 2, origin.getY() + layer + 1, origin.getZ() + 2);
    }

    private static void fillTower(CreateSceneBuilder scene, BlockPos origin, int height) {
        scene.world().modifyBlockEntity(origin, CompostTowerBlockEntity.class, be -> {
            be.setWidth(2);
            be.setHeight(height);
            be.setController(origin);
            be.applyFluidTankSize(4 * height);
            be.tankInventory.clear();
            int capacity = Math.max(be.tankInventory.getTankCapacity(0), 1);
            be.tankInventory.fill(new FluidStack(CRFluids.COMPOST_RESIDUE_FLUID.get(), capacity * 4 / 10), IFluidHandler.FluidAction.EXECUTE);
            if (height >= 2)
                be.tankInventory.fill(new FluidStack(CRFluids.COMPOST_TEA.get(), capacity * 3 / 10), IFluidHandler.FluidAction.EXECUTE);
            if (height >= 3)
                be.tankInventory.fill(new FluidStack(CRFluids.BIO_GAS.get(), capacity * 2 / 10), IFluidHandler.FluidAction.EXECUTE);
            syncFluidLevels(be);
        });
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 2; z++) {
                    BlockPos pos = origin.offset(x, y, z);
                    if (pos.equals(origin))
                        continue;
                    scene.world().modifyBlockEntity(pos, CompostTowerBlockEntity.class, be -> {
                        be.setWidth(2);
                        be.setHeight(height);
                        be.setController(origin);
                    });
                }
            }
        }
    }

    private static void syncFluidLevels(CompostTowerBlockEntity be) {
        be.fluidLevels.clear();
        be.gasLevels.clear();
        for (FluidStack stack : be.tankInventory.getFluidStacks()) {
            if (stack.isEmpty() || stack.getAmount() <= 0)
                continue;
            Fluid fluid = stack.getFluid();
            LerpedFloat level = LerpedFloat.linear().startWithValue(be.tankInventory.getFilledPercentage(fluid));
            if (fluid.getFluidType().isLighterThanAir())
                be.gasLevels.put(fluid, level);
            else
                be.fluidLevels.put(fluid, level);
        }
    }
}
