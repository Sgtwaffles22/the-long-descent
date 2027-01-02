package terra.client;

import static terra.Geology.Field.*;

import terra.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.*;

/** Draft-only controls. A click pans in world coordinates without generating chunks. */
final class AtlasScreen extends TerraScreen {
  private final TerrainScreen parent;
  private final long seed;
  private Geology geo;
  private TerrainPreview view;
  private int unit, trim;
  private int x, y, cx, cz, scale = 64, delay;

  private final net.minecraft.core.RegistryAccess access;

  AtlasScreen(TerrainScreen parent) {
    this(parent, parent.registries());
  }

  AtlasScreen(TerrainScreen parent, net.minecraft.core.RegistryAccess access) {
    super(Component.literal("Living Atlas"));
    this.parent = parent;
    this.access = access;
    seed = parent.previewSeed();
    geo = parent.draft().options().geology();
  }

  private TerrainScreen.Draft draft() {
    var d = parent.draft();
    var t = d.options();
    return new TerrainScreen.Draft(
        new TerrainOptions(
            t.depth(),
            t.caves(),
            t.frequency(),
            t.rivers(),
            t.thickness(),
            t.ores(),
            t.biomes(),
            geo,
            t.openings(),
            t.mountains(),
            t.generation(),
            t.shelfIslets()),
        d.size(),
        d.integrated());
  }

  private void refresh() {
    view = new TerrainPreview(access, parent.family(), draft(), seed, unit == 3 ? 3 : 4);
    view.pan(cx, cz, scale);
  }

  private void button(String text, int i, int j, int w, Runnable action) {
    addRenderableWidget(
        Button.builder(Component.literal(text), b -> action.run())
            .bounds(x + i, y + j - (j > 175 ? trim : 0), w, 18)
            .build());
  }

  private void slider(Geology.Field field, String label, int offset, String tip) {
    addRenderableWidget(
            new Steps(
                x + offset,
                y + 175 - trim,
                147,
                40,
                geo.get(field) / 5,
                n -> Component.literal(label + "  " + n * 5 + "%"),
                n -> {
                  geo = geo.with(field, n * 5);
                  delay = 5;
                }))
        .setTooltip(Tooltip.create(Component.literal(tip)));
  }

  private void zoom(int s) {
    scale = Math.clamp(s, 4, 128);
    view.pan(cx, cz, scale);
  }

  protected void init() {
    unit = height >= 228 ? 3 : 2;
    trim = unit == 3 ? 0 : 44;
    x = (width - 300) / 2;
    y = (height - 218 + trim) / 2;
    refresh();
    button("-", unit == 3 ? 206 : 140, 124 - trim, unit == 3 ? 44 : 29, () -> zoom(scale * 2));
    button("+", unit == 3 ? 254 : 173, 124 - trim, unit == 3 ? 46 : 29, () -> zoom(scale / 2));
    button(
        "Recenter",
        unit == 3 ? 206 : 140,
        145 - trim,
        unit == 3 ? 94 : 62,
        () -> {
          cx = cz = 0;
          zoom(64);
        });
    slider(
        LANDFORMS,
        "Frequency",
        0,
        "Regional landforms, coastal streams and deep chambers. Balanced at 100%.");
    slider(
        INTENSITY,
        "Intensity",
        153,
        "Changes relief, stream drop and chamber size. The build limit stays fixed.");
    button(
        "Reset",
        0,
        199,
        96,
        () -> {
          geo = geo.with(INTENSITY, 100).with(LANDFORMS, 100);
          delay = 0;
          rebuildWidgets();
        });
    button("Cancel", 102, 199, 96, this::onClose);
    button(
        "Done",
        204,
        199,
        96,
        () -> {
          parent.applyRelief(draft(), null);
          onClose();
        });
  }

  private boolean inside(double a, double b) {
    return a >= x && a < x + 66 * unit && b >= y + 19 && b < y + 151 - trim;
  }

  public boolean mouseClicked(double a, double b, int key) {
    if (key == 0 && inside(a, b)) {
      cx = Math.clamp(cx + (((int) a - x) / unit - 33) * scale, -29990000, 29990000);
      cz = Math.clamp(cz + (((int) b - y - 19) / unit - 22) * scale, -29990000, 29990000);
      view.pan(cx, cz, scale);
      return true;
    }
    return super.mouseClicked(a, b, key);
  }

  public void tick() {
    if (delay > 0 && --delay == 0) refresh();
  }

  public void onClose() {
    minecraft.setScreen(parent);
  }

  public void renderBackground(GuiGraphics g, int mx, int my, float f) {
    super.renderBackground(g, mx, my, f);
    int frame = Math.min(height, 228 - trim);
    panel(g, x - 9, (height - frame) / 2, 318, frame);
    mark(g, Mark.ATLAS, x + 1, y + 2, FOAM);
    g.drawString(font, title, x + 16, y + 3, 0xffe4c68c);
    String id = "Seed " + seed;
    g.drawString(font, id, x + 300 - font.width(id), y + 3, 0xffa4dcd4);
    g.fill(x, y + 19, x + 66 * unit, y + 151 - trim, 0xff0b121d);
    g.renderOutline(x - 1, y + 18, 66 * unit + 2, 44 * unit + 2, BRASS);
    view.draw(g, x, y + 19);
    if (inside(mx, my) && view.available()) {
      for (int i : new int[] {-1, 1}) {
        g.fill(mx + 2 * i, my, mx + 5 * i, my + 1, IVORY);
        g.fill(mx, my + 2 * i, mx + 1, my + 5 * i, IVORY);
      }
    }
    int[] shades = {0x195686, 0x78a851, 0x918675, 0xeff6ff, 0xd68950, 0xb74727, 0x4dcbd2};
    String[] labels = {
      "Water", "Lowlands", "Ridges", "Snow & ice", "Mesa", "Volcano", "Inlet / river"
    };
    for (int i = 0; i < labels.length; i++) {
      int j = y + 21 + i * 12;
      g.fill(x + 207, j, x + 215, j + 8, 0xff000000 | shades[i]);
      g.drawString(font, labels[i], x + 220, j, 0xffdbe6dd);
    }
    g.drawString(
        font,
        scale + (unit == 3 ? " blocks / px" : " b/px"),
        unit == 3 ? x + 206 : x + 139,
        unit == 3 ? y + 109 : y + 36,
        0xffe4c68c);
    String info =
        !view.available()
            ? "Preview unavailable"
            : delay > 0
                ? "Updating..."
                : inside(mx, my)
                    ? view.location((mx - x) / unit, (my - y - 19) / unit)
                    : unit == 3 ? "Approximate terrain   •   Click to pan" : "Click to pan";
    g.drawString(font, info, x, y + 157 - trim, 0xffa4dcd4);
  }
}
