package com.hp.jei_gateways.jei;

import com.hp.jei_gateways.JeiGateways;
import com.hp.jei_gateways.gateway.GatewayEntityRecipe;
import com.mojang.blaze3d.systems.RenderSystem;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.hp.hpslib.jei.compat.AbstractJeiCategory;
import org.hp.hpslib.jei.compat.JeiRecipeKey;
import org.hp.hpslib.jei.compat.JeiSlotCompat;
import org.hp.hpslib.jei.widget.ScrollableSlotPanelWidget;
import org.hp.hpslib.jei.widget.SlotPlacement;
import org.hp.hpslib.layout.JeiLayout;
import org.hp.hpslib.render.PanelRenderer;
import org.hp.hpslib.render.TextWrapUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// JEI 配方界面类别：展示 Gateway 实体珍珠每波包含的刷怪蛋与波次修饰符。
public class GatewayEntityCategory extends AbstractJeiCategory<GatewayEntityRecipe> {
    public static final JeiRecipeKey<GatewayEntityRecipe> RECIPE_KEY =
            JeiRecipeKey.create(JeiGateways.MODID, "gateway_entities", GatewayEntityRecipe.class);

    private static final int WIDTH = 200;
    private static final int HEIGHT = 200;

    private static final int HEADER_BOX_X = 6;
    private static final int HEADER_BOX_Y = 14;
    private static final int HEADER_BOX_WIDTH = 188;
    private static final int HEADER_BOX_HEIGHT = 46;

    private static final int HEADER_TEXT_X = 34;
    private static final int HEADER_NAME_Y = 8;
    private static final int HEADER_TEXT_MAX_WIDTH = HEADER_BOX_WIDTH - HEADER_TEXT_X - 4;
    private static final int HEADER_LINE_HEIGHT = 9;
    private static final int HEADER_MAX_LINES = 3;
    private static final int HEADER_TOOLTIP_GAP = 5;
    private static final int HEADER_BOTTOM_PADDING = 3;
    private static final int HEADER_SLOT_X = 10;
    private static final int HEADER_SLOT_Y = 8;

    private static final int CONTENT_X = 6;
    private static final int CONTENT_Y = 64;
    private static final int CONTENT_WIDTH = 188;
    private static final int CONTENT_BOTTOM_MARGIN = 6;
    private static final int MIN_CONTENT_HEIGHT = 50;
    private static final int MIN_HEIGHT = CONTENT_Y + MIN_CONTENT_HEIGHT + CONTENT_BOTTOM_MARGIN;

    private static final int INNER_PADDING_X = 10;
    private static final int CONTENT_TEXT_X = 4;
    private static final int WAVE_LEVEL_Y = 6;
    private static final int ENTITY_LABEL_Y = 20;
    private static final int EGG_GRID_Y = 36;
    private static final int EGG_GRID_COLUMNS = 7;
    private static final int SLOT_SPACING = 18;
    private static final int MODIFIER_LABEL_OFFSET = 14;
    private static final int MODIFIER_LINE_HEIGHT = 10;
    private static final int CONTENT_BOTTOM_PADDING = 8;
    private static final int CONTENT_TEXT_WIDTH = CONTENT_WIDTH - 16 - INNER_PADDING_X - CONTENT_TEXT_X - 4;

    public GatewayEntityCategory(IGuiHelper guiHelper, ItemStack iconStack) {
        super(
                RECIPE_KEY,
                Component.translatable("jei.jei_gateways.gateway_entities"),
                guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, iconStack)
        );
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return JeiLayout.fitHeight(HEIGHT, MIN_HEIGHT);
    }

    @Override
    protected ResourceLocation getRecipeId(GatewayEntityRecipe recipe) {
        return ResourceLocation.fromNamespaceAndPath(
                JeiGateways.MODID,
                recipe.gatewayId().getNamespace() + "/" + recipe.gatewayId().getPath() + "/wave_" + recipe.waveLevel()
        );
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GatewayEntityRecipe recipe, IFocusGroup focuses) {
        JeiSlotCompat.addItem(
                builder.addSlot(RecipeIngredientRole.RENDER_ONLY, HEADER_BOX_X + HEADER_SLOT_X, HEADER_BOX_Y + HEADER_SLOT_Y)
                        .setStandardSlotBackground()
                        .setSlotName("pearl"),
                recipe.pearl()
        ).addRichTooltipCallback((slot, tooltip) -> addPearlTooltip(recipe, tooltip));

        for (GatewayEntityRecipe.LinkedEntity entity : recipe.waveEntities()) {
            JeiSlotCompat.addItem(
                    builder.addSlot(RecipeIngredientRole.RENDER_ONLY, CONTENT_X + INNER_PADDING_X, CONTENT_Y + EGG_GRID_Y)
                            .setStandardSlotBackground(),
                    entity.spawnEgg()
            ).addRichTooltipCallback((slot, tooltip) -> addWaveEntityTooltip(entity, tooltip));
        }

        JeiSlotCompat.addInvisibleItem(builder, RecipeIngredientRole.INPUT, recipe.pearl());
        JeiSlotCompat.addInvisibleItem(builder, RecipeIngredientRole.OUTPUT, recipe.pearl());
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.INPUT, recipe.spawnEggs());
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.OUTPUT, recipe.spawnEggs());
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.INPUT, recipe.relatedItems());
        JeiSlotCompat.addInvisibleItems(builder, RecipeIngredientRole.OUTPUT, recipe.relatedItems());
    }

    @Override
    public void draw(GatewayEntityRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        drawFixedHeader(recipe, guiGraphics, HEADER_BOX_X, HEADER_BOX_Y, HEADER_BOX_WIDTH);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, GatewayEntityRecipe recipe, IFocusGroup focuses) {
        List<IRecipeSlotDrawable> eggSlots = JeiSlotCompat.collectSlotsExcludingNames(builder, Set.of("pearl"));
        List<SlotPlacement> placements = new ArrayList<>(eggSlots.size());
        for (int index = 0; index < eggSlots.size(); index++) {
            int x = INNER_PADDING_X + (index % EGG_GRID_COLUMNS) * SLOT_SPACING + 1;
            int y = EGG_GRID_Y + (index / EGG_GRID_COLUMNS) * SLOT_SPACING + 1;
            placements.add(new SlotPlacement(x, y));
        }
        int contentHeight = getHeight() - CONTENT_Y - CONTENT_BOTTOM_MARGIN;
        ScrollableSlotPanelWidget.builder(CONTENT_X, CONTENT_Y, CONTENT_WIDTH, contentHeight)
                .contentHeight(getContentHeight(recipe))
                .slots(eggSlots, placements)
                .contentDrawer((guiGraphics, visibleTop, visibleBottom) -> {
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                    drawScrollableContents(recipe, guiGraphics, 0, 0);
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                })
                .build()
                .register(builder, eggSlots);
    }

    private static void drawFixedHeader(GatewayEntityRecipe recipe, GuiGraphics guiGraphics, int x, int y, int width) {
        Font font = Minecraft.getInstance().font;
        PanelRenderer.drawPanel(guiGraphics, x, y, width, HEADER_BOX_HEIGHT);
        int textX = x + HEADER_TEXT_X;
        int nameLines = TextWrapUtil.drawWrapped(
                guiGraphics,
                font,
                Component.translatable("jei.jei_gateways.name", recipe.pearl().getHoverName()),
                textX,
                y + HEADER_NAME_Y,
                HEADER_TEXT_MAX_WIDTH,
                HEADER_LINE_HEIGHT,
                0xFF1F1F1F,
                HEADER_MAX_LINES
        );
        if (recipe.pearlTooltipText() != null) {
            int tooltipY = HEADER_NAME_Y + nameLines * HEADER_LINE_HEIGHT + HEADER_TOOLTIP_GAP;
            int tooltipLines = (HEADER_BOX_HEIGHT - HEADER_BOTTOM_PADDING - tooltipY) / HEADER_LINE_HEIGHT;
            TextWrapUtil.drawWrapped(guiGraphics, font, recipe.pearlTooltipText(), textX, y + tooltipY, HEADER_TEXT_MAX_WIDTH, HEADER_LINE_HEIGHT, 0xFF4A4A4A, tooltipLines);
        }
    }

    private static void drawScrollableContents(GatewayEntityRecipe recipe, GuiGraphics guiGraphics, int x, int y) {
        Font font = Minecraft.getInstance().font;
        int contentX = x + INNER_PADDING_X + CONTENT_TEXT_X;
        guiGraphics.drawString(font, Component.translatable("jei.jei_gateways.wave_level", recipe.waveLevel(), recipe.waveCount()), contentX, y + WAVE_LEVEL_Y, 0xFF1F1F1F, false);
        guiGraphics.drawString(font, Component.translatable("jei.jei_gateways.wave_entities"), contentX, y + ENTITY_LABEL_Y, 0xFF2A2A2A, false);

        int modifierLabelY = getModifierStartY(recipe);
        guiGraphics.drawString(font, Component.translatable("jei.jei_gateways.wave_modifiers"), contentX, y + modifierLabelY, 0xFF2A2A2A, false);

        int lineY = y + modifierLabelY + MODIFIER_LABEL_OFFSET;
        if (recipe.waveModifiers().isEmpty()) {
            guiGraphics.drawString(font, Component.translatable("jei.jei_gateways.no_wave_modifiers"), contentX, lineY, 0xFF666666, false);
            return;
        }
        for (Component modifier : recipe.waveModifiers()) {
            int modifierLines = TextWrapUtil.drawWrapped(guiGraphics, font, modifier, contentX, lineY, CONTENT_TEXT_WIDTH, MODIFIER_LINE_HEIGHT, 0xFF5D5DFF, Integer.MAX_VALUE);
            lineY += modifierLines * MODIFIER_LINE_HEIGHT;
        }
    }

    private static void addPearlTooltip(GatewayEntityRecipe recipe, ITooltipBuilder tooltip) {
        tooltip.add(Component.translatable("jei.jei_gateways.name", recipe.pearl().getHoverName()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("jei.jei_gateways.wave_level", recipe.waveLevel(), recipe.waveCount()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("jei.jei_gateways.entity_count", recipe.entityCount()).withStyle(ChatFormatting.GRAY));
        if (recipe.pearlTooltipText() != null) {
            tooltip.add(recipe.pearlTooltipText().copy().withStyle(ChatFormatting.GRAY));
        }
    }

    private static void addWaveEntityTooltip(GatewayEntityRecipe.LinkedEntity entity, ITooltipBuilder tooltip) {
        tooltip.add(entity.displayName().copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("jei.jei_gateways.entity_stack_count", entity.count()).withStyle(ChatFormatting.GRAY));
        for (Component modifier : entity.modifiers()) {
            tooltip.add(modifier.copy().withStyle(ChatFormatting.GRAY));
        }
    }

    private static int getContentHeight(GatewayEntityRecipe recipe) {
        int modifierLines = Math.max(1, getModifierLineCount(recipe));
        return getModifierStartY(recipe) + MODIFIER_LABEL_OFFSET + modifierLines * MODIFIER_LINE_HEIGHT + CONTENT_BOTTOM_PADDING;
    }

    private static int getModifierLineCount(GatewayEntityRecipe recipe) {
        Font font = Minecraft.getInstance().font;
        return recipe.waveModifiers().stream()
                .mapToInt(modifier -> TextWrapUtil.lineCount(font, modifier, CONTENT_TEXT_WIDTH))
                .sum();
    }

    private static int getModifierStartY(GatewayEntityRecipe recipe) {
        int rows = Math.max(1, (recipe.waveEntities().size() + EGG_GRID_COLUMNS - 1) / EGG_GRID_COLUMNS);
        return EGG_GRID_Y + rows * SLOT_SPACING + 4;
    }
}
