package com.crescent.client;

import com.crescent.CrescentMod;
import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** The Crescent Guide: chapters on the left, one page with real recipes on the right. */
public class GuideScreen extends Screen {
	private record Recipe(String kind, List<String> grid, String result, int count) {}
	private record Page(String title, String text, List<Recipe> recipes, List<String> items) {}
	private record Chapter(String title, String icon, List<Page> pages) {}
	private record Book(List<Chapter> chapters) {}

	private static final int INK = 0xFFE9E6FF, SOFT = 0xFFA9A3DC, GOLD = 0xFFF3CF86, CYAN = 0xFF7FE9FF, SIDE = 98, SLOT = 18;
	private static Book book;
	/** The guide reopens where the player left it. */
	private static int chapter, page;
	private final Map<String, ItemStack> stacks = new HashMap<>();
	private final List<Object[]> hover = new ArrayList<>();
	private int x, y, w, h;

	public GuideScreen() { super(Component.translatable("item.crescent.crescent_guide")); }

	/** Opens a chosen page. Used by the automatic test. */
	public static GuideScreen at(int chapterIndex, int pageIndex) { chapter = chapterIndex; page = pageIndex; return new GuideScreen(); }

	private static Book book() {
		if (book == null) try (InputStream in = GuideScreen.class.getResourceAsStream("/assets/crescent/guide/guide.json")) {
			if (in == null) throw new IOException("missing guide.json");
			book = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Book.class);
		} catch (IOException e) {
			CrescentMod.LOGGER.error("Could not read the Crescent Guide", e);
			book = new Book(List.of(new Chapter("Guide", "minecraft:book", List.of(new Page("Guide", "The guide could not be read.", List.of(), List.of())))));
		}
		return book;
	}

	private Page current() {
		List<Chapter> all = book().chapters();
		chapter = Math.clamp(chapter, 0, all.size() - 1);
		page = Math.clamp(page, 0, all.get(chapter).pages().size() - 1);
		return all.get(chapter).pages().get(page);
	}

	@Override
	protected void init() {
		w = Math.min(400, width - 12);
		h = Math.min(236, height - 12);
		x = (width - w) / 2;
		y = (height - h) / 2;
		current();
		List<Chapter> all = book().chapters();
		int step = Math.min(24, (h - 30) / all.size());
		for (int i = 0; i < all.size(); i++) {
			int index = i;
			Button b = Button.builder(Component.literal(all.get(i).title()), button -> go(index, 0)).pos(x + 24, y + 24 + i * step).size(SIDE - 26, step - 4).build();
			b.active = i != chapter;
			addRenderableWidget(b);
		}
		int pages = all.get(chapter).pages().size();
		Button back = Button.builder(Component.literal("<"), button -> turn(-1)).pos(x + SIDE + 8, y + h - 22).size(24, 16).build();
		Button next = Button.builder(Component.literal(">"), button -> turn(1)).pos(x + w - 32, y + h - 22).size(24, 16).build();
		back.active = chapter > 0 || page > 0;
		next.active = chapter < all.size() - 1 || page < pages - 1;
		addRenderableWidget(back);
		addRenderableWidget(next);
	}

	private void go(int c, int p) { chapter = c; page = p; rebuildWidgets(); }

	private void turn(int by) {
		List<Chapter> all = book().chapters();
		int p = page + by;
		if (p < 0) { if (chapter > 0) go(chapter - 1, all.get(chapter - 1).pages().size() - 1); }
		else if (p >= all.get(chapter).pages().size()) { if (chapter < all.size() - 1) go(chapter + 1, 0); }
		else go(chapter, p);
	}

	private ItemStack stack(String id, int count) {
		return stacks.computeIfAbsent(id + "*" + count, k -> id.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)), count));
	}

	private void slot(GuiGraphicsExtractor g, String id, int count, int sx, int sy) {
		g.fill(sx, sy, sx + SLOT, sy + SLOT, 0xFF4A4390);
		g.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0xFF17123A);
		ItemStack s = stack(id, count);
		if (s.isEmpty()) return;
		g.item(s, sx + 1, sy + 1);
		if (count > 1) g.itemDecorations(font, s, sx + 1, sy + 1);
		hover.add(new Object[] {s, sx, sy});
	}

	private void recipe(GuiGraphicsExtractor g, Recipe r, int rx, int ry) {
		boolean grid = r.kind().equals("craft");
		int cols = grid ? 3 : r.grid().size(), top = grid ? ry : ry + SLOT;
		for (int i = 0; i < r.grid().size(); i++) slot(g, r.grid().get(i), 1, rx + i % cols * SLOT, top + i / cols * SLOT);
		int ax = rx + cols * SLOT + 5;
		g.text(font, ">", ax, ry + SLOT + 5, GOLD, false);
		slot(g, r.result(), r.count(), ax + 11, ry + SLOT);
		if (!grid) g.text(font, r.kind().equals("smith") ? "Smithing table" : "Furnace", rx, ry + 6, SOFT, false);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		extractBackground(g);
		hover.clear();
		// a night-blue book with a gold border
		g.fill(x - 3, y - 3, x + w + 3, y + h + 3, 0xFF0A0720);
		g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFFB98A3C);
		g.fillGradient(x, y, x + w, y + h, 0xFF241B5A, 0xFF120C34);
		g.fill(x + SIDE, y + 4, x + SIDE + 1, y + h - 4, 0xFF5B52A8);
		g.text(font, "Crescent Guide", x + 8, y + 9, GOLD, false);
		List<Chapter> all = book().chapters();
		int step = Math.min(24, (h - 30) / all.size());
		for (int i = 0; i < all.size(); i++) g.item(stack(all.get(i).icon(), 1), x + 5, y + 24 + i * step + (step - 20) / 2);

		Page p = current();
		int left = x + SIDE + 10, room = w - SIDE - 20, ty = y + 26, bottom = y + h - 26;
		g.text(font, p.title(), left, y + 9, CYAN, false);
		g.fill(left, y + 20, left + room, y + 21, 0xFF5B52A8);
		int rows = (p.recipes().size() + 1) / 2, block = 58;
		int below = rows * block + (p.items().isEmpty() ? 0 : SLOT + 4);
		List<List<FormattedCharSequence>> paragraphs = new ArrayList<>();
		float scale = 1;
		// Shrink long pages a little rather than cutting them off.
		for (; scale > 0.55F; scale -= 0.05F) {
			paragraphs.clear();
			float tall = 0;
			for (String line : p.text().split("\n")) {
				List<FormattedCharSequence> wrapped = line.isEmpty() ? List.of() : font.split(Component.literal(line), (int) (room / scale));
				paragraphs.add(wrapped);
				tall += wrapped.isEmpty() ? 5 : wrapped.size() * 10;
			}
			if (ty + tall * scale + below <= bottom) break;
		}
		g.pose().pushMatrix();
		g.pose().translate(left, ty);
		g.pose().scale(scale, scale);
		float line = 0;
		for (List<FormattedCharSequence> paragraph : paragraphs) {
			if (paragraph.isEmpty()) { line += 5; continue; }
			for (FormattedCharSequence text : paragraph) { g.text(font, text, 0, (int) line, INK, false); line += 10; }
		}
		g.pose().popMatrix();
		int ry = (int) (ty + line * scale) + 3;
		for (int i = 0; i < p.items().size(); i++) slot(g, p.items().get(i), 1, left + i * (SLOT + 3), ry);
		if (!p.items().isEmpty()) ry += SLOT + 4;
		for (int i = 0; i < p.recipes().size(); i++) recipe(g, p.recipes().get(i), left + i % 2 * (room / 2 + 4), ry + i / 2 * block);

		String count = "Page " + (page + 1) + " of " + all.get(chapter).pages().size();
		g.text(font, count, left + (room - font.width(count)) / 2, y + h - 18, SOFT, false);
		renderables.forEach(r -> r.extractRenderState(g));
		int mx = g.mouseX(), my = g.mouseY();
		for (Object[] s : hover) {
			int sx = (int) s[1], sy = (int) s[2];
			if (mx >= sx && mx < sx + SLOT && my >= sy && my < sy + SLOT) g.setTooltipForNextFrame(font, (ItemStack) s[0], mx, my);
		}
	}

	@Override
	public boolean isPauseScreen() { return false; }
}
