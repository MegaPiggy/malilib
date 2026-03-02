package fi.dy.masa.malilib.gui;

import java.util.*;
import javax.annotation.Nullable;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import fi.dy.masa.malilib.MaLiLib;
import fi.dy.masa.malilib.config.IConfigBlockState;
import fi.dy.masa.malilib.gui.interfaces.IDialogHandler;
import fi.dy.masa.malilib.gui.interfaces.ITextFieldListener;
import fi.dy.masa.malilib.gui.wrappers.TextFieldType;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.render.RenderUtils;
import fi.dy.masa.malilib.util.KeyCodes;
import fi.dy.masa.malilib.util.StringUtils;

@ApiStatus.Experimental
public class GuiBlockStateEditor extends GuiDialogBase
{
	protected final IConfigBlockState config;
	protected final String configName;
	protected final @Nullable IDialogHandler dialogHandler;
	protected int x;
	protected int y;
	protected int modelSize;
	protected int modelX;
	protected int modelY;
	protected int maxLength;
	protected int elementHeight;
	protected GuiTextFieldGeneric textFieldBlockName;
	protected HashMap<String, GuiTextFieldGeneric> textFieldBlockProps = new HashMap<>();
	protected BlockState blockState;
	protected Block block;
	protected Collection<Property<?>> props;

	public GuiBlockStateEditor(IConfigBlockState config, String name, @Nullable IDialogHandler dialogHandler, Screen parent)
	{
		this.config = config;
		this.configName = name;
		this.dialogHandler = dialogHandler;

		if (this.dialogHandler == null)
		{
			this.setParent(parent);
		}

		this.title = GuiBase.TXT_BOLD + StringUtils.translate("malilib.gui.title.block_state_editor", this.configName) + GuiBase.TXT_RST;
		final int titleWidth = this.getStringWidth(this.title);
		this.maxLength = titleWidth + 20;

		this.elementHeight = 14;
		this.blockState = this.config.getBlockStateValue();
		this.block = this.blockState.getBlock();
		this.props = this.blockState.getProperties();

		final int propSize = this.props.size();
		final int blockNameLines = (this.elementHeight + 2) * 3;
		final int propLines = ((this.elementHeight + 2) * 4) * propSize;
		this.modelSize = 64;

		this.setWidthAndHeight((titleWidth + 80), (propLines + blockNameLines + 30));
		this.centerOnScreen();
		this.init(this.dialogWidth, this.dialogHeight);
	}

	@Override
	public void setPosition(int left, int top)
	{
		super.setPosition(left, top);

		this.x = this.dialogLeft + 6;
		this.y = this.dialogTop + this.elementHeight;
		this.modelX = this.x - (this.dialogWidth / 2) + 20;
		this.modelY = this.y;
	}

	@Override
	public void initGui()
	{
		this.clearElements();

		int x = this.x + 10;
		int y = this.y + 10;

		// Properties Box
		this.addBlockName(x, y);
		y += (this.elementHeight * 2) + 2 + 6;
		this.addBlockProperties(x, y);

		// Model Box
		this.addBlockStateDisplay();        // ModelInGui()
	}

	private void addBlockName(int x, int y)
	{
		final String str = StringUtils.translate("malilib.gui.label.block_state_editor.block_name");
		this.addLabel(x, y, this.getStringWidth(str), this.elementHeight, COLOR_WHITE, str);
		y += this.elementHeight + 2;
		this.textFieldBlockName = new GuiTextFieldGeneric(x, y, this.dialogWidth - 40, this.elementHeight, this.font);
		this.textFieldBlockName.setValue(BuiltInRegistries.BLOCK.getKey(this.block).toString());
		this.textFieldBlockName.setMaxLength(this.maxLength);
		this.addTextField(this.textFieldBlockName, new BlockNameTextFieldListener(this), TextFieldType.STRING);
		y += this.elementHeight + 2;
	}

	private void addBlockStateDisplay()
	{
		final String str = StringUtils.translate("malilib.gui.label.block_state_editor.block_display");
		this.addLabel(this.modelX + 6, this.modelY + 6, this.getStringWidth(str), this.elementHeight, COLOR_WHITE, str);
	}

	private void addBlockProperties(int x, int y)
	{
		int count = 1;
		final String str = StringUtils.translate("malilib.gui.label.block_state_editor.block_properties");
		this.addLabel(x, y, this.getStringWidth(str), this.elementHeight, COLOR_WHITE, str);
		y += this.elementHeight + 2;

		for (Property<?> prop : this.props)
		{
			this.addEachBlockProperty(x, y, prop, count++);
			y += (this.elementHeight * 4) + 2;
		}
	}

	private <T extends Comparable<T>> void addEachBlockProperty(int x, int y, Property<@NonNull T> prop, int index)
	{
		final String name = prop.getName();
		final List<T> validValues = prop.getPossibleValues();
		String str = StringUtils.translate("malilib.gui.label.block_state_editor.property.name", index, name);
		this.addLabel(x, y, this.getStringWidth(str), this.elementHeight, COLOR_WHITE, str);
		y += this.elementHeight + 2;

		List<String> validValueStrings = new ArrayList<>();
		for (T value : validValues)
		{
			validValueStrings.add(value.toString());
		}

		str = StringUtils.translate("malilib.gui.label.block_state_editor.property.potenial_values", validValueStrings.toString());
		this.addLabel(x, y, this.getStringWidth(str), this.elementHeight, COLOR_WHITE, str);
		y += this.elementHeight + 2;
		this.textFieldBlockProps.put(name, new GuiTextFieldGeneric(x, y, this.dialogWidth - 40, this.elementHeight, this.font));

		T value = null;
		String valStr = "";

		try
		{
			value = this.blockState.getValue(prop);
		}
		catch (Exception ignored) {}

		if (value != null)
		{
			valStr = value.toString();
		}

		this.textFieldBlockProps.get(name).setValue(valStr);
		this.textFieldBlockProps.get(name).setMaxLength(this.maxLength);
		this.addTextField(this.textFieldBlockProps.get(name), new PropertyValueTextFieldListener(this, name), TextFieldType.STRING);
		y += this.elementHeight + 2;
	}

	@Override
	public void removed()
	{
		// TODO -- save Config
		super.removed();
	}

	@Override
	public void render(@NotNull GuiGraphics ctx, int mouseX, int mouseY, float partialTicks)
	{
		if (this.getParent() != null)
		{
			this.getParent().render(ctx, mouseX, mouseY, partialTicks);
		}

		super.render(ctx, mouseX, mouseY, partialTicks);
		this.drawBlockStateInGui(GuiContext.fromGuiGraphics(ctx), mouseX, mouseY);
	}

	private void drawBlockStateInGui(GuiContext ctx, int mouseX, int mouseY)
	{
		RenderUtils.renderModelInGui(ctx, this.modelX + 6, this.modelY + 6 + (this.elementHeight + 2), this.modelSize, this.blockState, 0.75F, 0.0F);
	}

	@Override
	protected void drawScreenBackground(GuiContext ctx, int mouseX, int mouseY)
	{
		RenderUtils.drawOutlinedBox(ctx, this.dialogLeft, this.dialogTop, this.dialogWidth, this.dialogHeight, 0xFF000000, COLOR_HORIZONTAL_BAR);

		// Model Box
		RenderUtils.drawOutlinedBox(ctx, this.modelX, this.modelY, (this.modelSize + (this.elementHeight + 2)), (this.modelSize + ((this.elementHeight + 2) * 2)), 0xFF000000, COLOR_HORIZONTAL_BAR);
	}

	@Override
	protected void drawTitle(GuiContext ctx, int mouseX, int mouseY, float partialTicks)
	{
		this.drawStringWithShadow(ctx, this.title, this.dialogLeft + 10, this.dialogTop + 6, COLOR_WHITE);
	}

	@Override
	public boolean keyPressed(@NotNull KeyEvent input)
	{
		return this.onKeyTyped(input);
	}

	@Override
	public boolean onKeyTyped(KeyEvent input)
	{
		if (input.key() == KeyCodes.KEY_ESCAPE && this.dialogHandler != null)
		{
			this.dialogHandler.closeDialog();
			return true;
		}
		else
		{
			return super.onKeyTyped(input);
		}
	}

	protected record BlockNameTextFieldListener(GuiBlockStateEditor gui)
			implements ITextFieldListener<GuiTextFieldGeneric>
	{
		@Override
		public boolean onTextChange(GuiTextFieldGeneric textField)
		{
			MaLiLib.LOGGER.error("BlockNameTextFieldListener#onTextChange: [{}]", textField.getValue());
			return false;
		}
	}

	protected record PropertyValueTextFieldListener(GuiBlockStateEditor gui, String name)
			implements ITextFieldListener<GuiTextFieldGeneric>
	{
		@Override
		public boolean onTextChange(GuiTextFieldGeneric textField)
		{
			MaLiLib.LOGGER.error("PropertyValueTextFieldListener#onTextChange: [{}]", textField.getValue());
			return false;
		}
	}
}
