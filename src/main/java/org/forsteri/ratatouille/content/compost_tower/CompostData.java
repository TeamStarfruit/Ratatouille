package org.forsteri.ratatouille.content.compost_tower;

import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.foundation.recipe.RecipeFinder;
import com.simibubi.create.foundation.recipe.trie.AbstractVariant;
import com.simibubi.create.foundation.recipe.trie.RecipeTrie;
import com.simibubi.create.foundation.recipe.trie.RecipeTrieFinder;
import joptsimple.internal.Strings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import org.forsteri.ratatouille.util.Lang;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class CompostData {
    public int sizeLevel;
    public int tempLevel;
    public int updateRequired;
    public int timer;
    public CompostingRecipe lastRecipe;
    private ResourceLocation lastLayerRecipeId;
    private final List<Fluid> lastLayerProducts = new ArrayList<>();
    private Fluid[] layerOutputs = new Fluid[0];
    private int lastTowerHeight;
    private static final Object compostingRecipesKey = new Object();

    public void clear() {
        sizeLevel = 0;
        tempLevel = 0;
        timer = 0;
        lastRecipe = null;
        lastLayerRecipeId = null;
        lastLayerProducts.clear();
        layerOutputs = new Fluid[0];
        lastTowerHeight = 0;
    }

    public Fluid getLayerFluid(int height) {
        if (height < 0 || height >= layerOutputs.length)
            return Fluids.EMPTY;
        Fluid fluid = layerOutputs[height];
        return fluid == null ? Fluids.EMPTY : fluid;
    }

    public boolean updateCompostTower(CompostTowerBlockEntity controller) {
        assert controller.getLevel() != null;

        BlockPos controllerPos = controller.getBlockPos();
        Level level = controller.getLevel();
        updateRequired--;

        int prevTemp = tempLevel;
        tempLevel = 0;

        for (int xOffset = 0; xOffset < controller.getWidth(); xOffset++) {
            for (int zOffset = 0; zOffset < controller.getWidth(); zOffset++) {
                BlockPos pos = controllerPos.offset(xOffset, -1, zOffset);
                BlockState blockState = level.getBlockState(pos);

                float heat = BoilerHeater.findHeat(level, pos, blockState);
                if (heat > 0) {
                    tempLevel += (int) heat;
                }
            }
        }
        tempLevel = Mth.clamp(tempLevel, 0, 8);
        return tempLevel != prevTemp;
    }

    public void tick(CompostTowerBlockEntity controller) {
        if (updateCompostTower(controller))
            controller.notifyUpdate();

        assert controller.getLevel() != null;

        if (timer > 0) {
            timer -= getProcessingSpeed();
            if (controller.getLevel().isClientSide) return;

            if (timer <= 0) {
                if (!CompostingRecipe.match(controller, lastRecipe)) {
                    updateLastRecipe(controller);
                    return;
                }

                CompostingRecipe.apply(controller, lastRecipe);
                controller.notifyUpdate();
            }
        } else  {
            updateLastRecipe(controller);
        }
    }

    public boolean evaluate(CompostTowerBlockEntity tower) {
        assert tower.getLevel() != null;

        int sizeLevelBefore = sizeLevel;
        int heightBefore = lastTowerHeight;

        sizeLevel = tower.getWidth() * tower.getHeight() * tower.getWidth() / 4;
        sizeLevel = Mth.clamp(sizeLevel, 0, 8);
        lastTowerHeight = tower.getHeight();

        if (lastTowerHeight != heightBefore)
            rebuildLayersFromCurrentRecipe(tower.getHeight());

        return sizeLevelBefore != sizeLevel || lastTowerHeight != heightBefore;
    }


    public void read(CompoundTag compound, boolean ignoredClientPacket) {
        sizeLevel = compound.getInt("sizeCount");
        tempLevel = compound.getInt("tempCount");
        lastTowerHeight = compound.getInt("layerTowerHeight");
        lastLayerRecipeId = compound.contains("lastLayerRecipeId")
                ? new ResourceLocation(compound.getString("lastLayerRecipeId"))
                : null;
        lastLayerProducts.clear();
        lastLayerProducts.addAll(readFluidList(compound.getList("lastLayerProducts", Tag.TAG_STRING)));
        List<Fluid> layers = readFluidList(compound.getList("layerOutputs", Tag.TAG_STRING));
        layerOutputs = layers.toArray(new Fluid[0]);
    }

    public void write(CompoundTag compound, boolean ignoredClientPacket) {
        compound.putInt("sizeCount", sizeLevel);
        compound.putInt("tempCount", tempLevel);
        compound.putInt("layerTowerHeight", lastTowerHeight);
        if (lastLayerRecipeId != null)
            compound.putString("lastLayerRecipeId", lastLayerRecipeId.toString());
        compound.put("lastLayerProducts", writeFluidList(lastLayerProducts));
        compound.put("layerOutputs", writeFluidList(Arrays.asList(layerOutputs)));
    }

    public MutableComponent getSizeComponent(boolean forGoggles, boolean useBlocksAsBars, ChatFormatting... styles) {
        return componentHelper("size", sizeLevel, forGoggles, useBlocksAsBars, styles);
    }

    public MutableComponent getHeatComponent(boolean forGoggles, boolean useBlocksAsBars, ChatFormatting... styles) {
        return componentHelper("heat", tempLevel, forGoggles, useBlocksAsBars, styles);
    }

    private MutableComponent componentHelper(String label, int level, boolean forGoggles, boolean useBlocksAsBars,
                                             ChatFormatting... styles) {
        MutableComponent base = useBlocksAsBars ? blockComponent(level) : barComponent(level);

        if (!forGoggles)
            return base;

        ChatFormatting style1 = styles.length >= 1 ? styles[0] : ChatFormatting.GRAY;
        ChatFormatting style2 = styles.length >= 2 ? styles[1] : ChatFormatting.DARK_GRAY;

        return Lang.translateDirect("compost_tower." + label)
                .withStyle(style1)
                .append(Lang.translateDirect("compost_tower." + label + "_dots")
                        .withStyle(style2))
                .append(base);
    }

    private MutableComponent blockComponent(int level) {
        int clamped = Mth.clamp(level, 0, 8);
        return Component.literal("\u2588".repeat(clamped) + "\u2591".repeat(8 - clamped));}

    private MutableComponent barComponent(int level) {
        return Component.empty()
                .append(bars(Math.max(0, 0 - 1), ChatFormatting.DARK_GREEN))
                .append(bars(0 > 0 ? 1 : 0, ChatFormatting.GREEN))
                .append(bars(Math.max(0, level - 0), ChatFormatting.DARK_GREEN))
                .append(bars(Math.max(0, 8 - level), ChatFormatting.DARK_RED))
                .append(bars(Math.max(0, Math.min(18 - 8, ((8 / 5 + 1) * 5) - 8)),
                        ChatFormatting.DARK_GRAY));

    }

    private MutableComponent bars(int level, ChatFormatting format) {
        return Component.literal(Strings.repeat('|', level))
                .withStyle(format);
    }

    public @NotNull MutableComponent getLevelComponent() {
        int compostTowerLevel = Math.min(this.sizeLevel, this.tempLevel);
        if (compostTowerLevel == 0) {
            return Lang.translateDirect("compost_tower.idle", new Object[0]);
        } else {
            return compostTowerLevel >= 8 ? Lang.translateDirect("compost_tower.max_lvl", new Object[0]) : Lang.translateDirect("compost_tower.lvl", new Object[0]).append(String.valueOf(compostTowerLevel));
        }
    }

    public boolean addToGoggleTooltip(List<Component> tooltip, boolean ignoredIsPlayerSneaking) {
        Component indent = Component.literal("    ");
        Component indent2 = Component.literal("     ");

        tooltip.add(indent.copy()
                .append(Lang.translateDirect("compost_tower.status")
                        .append(this.getLevelComponent().withStyle(ChatFormatting.GREEN))));

        tooltip.add(indent2.copy().append(this.getSizeComponent(true, false)));
        tooltip.add(indent2.copy().append(this.getHeatComponent(true, false)));

        return true;
    }

    public int getProcessingSpeed() {
        if(Math.min(this.sizeLevel, this.tempLevel) == 0 )
            return 16;
        else
            return (int) (sizeLevel / 8.0 * tempLevel / 8.0 * 512);
    }

    private void updateLastRecipe(CompostTowerBlockEntity controller) {
        if (CompostingRecipe.match(controller, lastRecipe)) {
            timer = lastRecipe.getProcessingDuration();
            onLastRecipeChanged(controller);
            controller.notifyUpdate();
            return;
        }

        List<CompostingRecipe> list = new ArrayList<>();
        try {
            RecipeTrie<?> trie = RecipeTrieFinder.get(getRecipeCacheKey(), controller.getLevel(), this::matchStaticFilters);
            Set<AbstractVariant> availableVariants = RecipeTrie.getVariants(controller.inputInventory, controller.tankInventory);

            for (Recipe<?> r : trie.lookup(availableVariants))
                if (CompostingRecipe.match(controller, r))
                    list.add((CompostingRecipe) r);
        } catch (Exception e) {
            list.clear();

            for (Recipe<?> r : RecipeFinder.get(getRecipeCacheKey(), controller.getLevel(), this::matchStaticFilters))
                if (CompostingRecipe.match(controller, r))
                    list.add((CompostingRecipe) r);
        }

        list.sort((r1, r2) -> r2.getIngredients().size() - r1.getIngredients().size());

        if (!list.isEmpty()) {
            lastRecipe = list.get(0);
            timer = lastRecipe.getProcessingDuration();
            onLastRecipeChanged(controller);
            controller.notifyUpdate();
        } else {
            lastRecipe = null;
            timer = 100;
            controller.notifyUpdate();
        }
    }

    private void onLastRecipeChanged(CompostTowerBlockEntity controller) {
        if (lastRecipe == null)
            return;
        if (lastRecipe.getId().equals(lastLayerRecipeId))
            return;
        lastLayerRecipeId = lastRecipe.getId();
        lastLayerProducts.clear();
        lastLayerProducts.addAll(extractRecipeFluids(lastRecipe));
        rebuildLayerOutputs(controller.getHeight());
    }

    private void rebuildLayersFromCurrentRecipe(int height) {
        if (lastRecipe != null) {
            lastLayerRecipeId = lastRecipe.getId();
            lastLayerProducts.clear();
            lastLayerProducts.addAll(extractRecipeFluids(lastRecipe));
        }
        if (lastLayerProducts.isEmpty())
            return;
        rebuildLayerOutputs(height);
    }

    public void restoreLayersAfterStructureUpdate(CompostFluidTank tank, int height) {
        lastTowerHeight = height;
        if (lastLayerProducts.isEmpty()) {
            for (FluidStack stack : tank.getFluidStacks()) {
                if (stack.isEmpty() || stack.getAmount() <= 0)
                    continue;
                Fluid fluid = stack.getFluid();
                if (fluid != Fluids.EMPTY && !lastLayerProducts.contains(fluid))
                    lastLayerProducts.add(fluid);
            }
        }
        if (!lastLayerProducts.isEmpty())
            rebuildLayerOutputs(height);
    }

    private void rebuildLayerOutputs(int height) {
        int layers = Math.max(height, 1);
        layerOutputs = new Fluid[layers];

        List<Fluid> liquids = lastLayerProducts.stream()
                .filter(fluid -> fluid != null && fluid != Fluids.EMPTY && !fluid.getFluidType().isLighterThanAir())
                .distinct()
                .sorted(Comparator.comparingInt((Fluid fluid) -> fluid.getFluidType().getDensity()).reversed())
                .toList();
        List<Fluid> gases = lastLayerProducts.stream()
                .filter(fluid -> fluid != null && fluid != Fluids.EMPTY && fluid.getFluidType().isLighterThanAir())
                .distinct()
                .sorted(Comparator.comparingInt((Fluid fluid) -> fluid.getFluidType().getDensity()))
                .toList();

        for (int i = 0; i < liquids.size() && i < layers; i++)
            layerOutputs[i] = liquids.get(i);

        for (int j = 0; j < gases.size(); j++) {
            int index = layers - 1 - j;
            if (index < 0)
                break;
            if (layerOutputs[index] == null)
                layerOutputs[index] = gases.get(j);
        }
    }

    private static List<Fluid> extractRecipeFluids(CompostingRecipe recipe) {
        LinkedHashSet<Fluid> fluids = new LinkedHashSet<>();
        for (FluidStack stack : recipe.getFluidResults()) {
            if (stack == null || stack.isEmpty())
                continue;
            fluids.add(stack.getFluid());
        }
        return new ArrayList<>(fluids);
    }

    private static ListTag writeFluidList(List<Fluid> fluids) {
        ListTag list = new ListTag();
        for (Fluid fluid : fluids) {
            if (fluid == null || fluid == Fluids.EMPTY)
                list.add(StringTag.valueOf(""));
            else {
                ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid);
                list.add(StringTag.valueOf(id.toString()));
            }
        }
        return list;
    }

    private static List<Fluid> readFluidList(ListTag list) {
        List<Fluid> fluids = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            String id = list.getString(i);
            if (id.isEmpty()) {
                fluids.add(null);
                continue;
            }
            Fluid fluid = BuiltInRegistries.FLUID.get(new ResourceLocation(id));
            fluids.add(fluid == Fluids.EMPTY ? null : fluid);
        }
        return fluids;
    }

    private boolean matchStaticFilters(Recipe<?> recipe) {
        return recipe instanceof CompostingRecipe;
    }

    protected Object getRecipeCacheKey() {
        return compostingRecipesKey;
    }
}
