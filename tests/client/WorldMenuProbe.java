package terra.client;

import java.util.*;
import java.util.concurrent.atomic.*;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.WorldTypeEntry;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.util.FormattedCharSequence;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;

/** Exercise Minecraft buttons without launching a graphics context. */
public final class WorldMenuProbe {
  static void require(boolean ok) {
    if (!ok) throw new AssertionError();
  }

  static WorldTypeEntry entry(String id) {
    var key = ResourceKey.create(Registries.WORLD_PRESET, ResourceLocation.parse(id));
    return new WorldTypeEntry(Holder.Reference.createStandAlone(new HolderOwner<>() {}, key));
  }

  static final List<String> presets =
      List.of(
          "minecraft:normal",
          "terra:ascension",
          "terra:ascension_vanilla",
          "terra:ascension_large",
          "terra:ascension_large_vanilla",
          "terra:beyond",
          "terra:classic",
          "terra:hadal",
          "terra:hadal_vanilla",
          "terra:large_oceans",
          "terra:large_oceans_vanilla",
          "other:hadal",
          "minecraft:flat");

  static void model() {
    for (int i = 0; i < presets.size(); i++) {
      String id = presets.get(i);
      var options = new WorldChoices<>(presets, id, v -> v);
      require(options.size() == 5);
      if (i == 5 || i == 6) require(options.selected() == -1 && options.result() == null);
      else require(options.result().equals(id));
      require(options.configurable(options.selected()) == (i >= 1 && i <= 4 || i >= 7 && i <= 10));
      for (int row = 1; row <= 2; row++) {
        options.choose(row);
        for (boolean large : new boolean[] {true, false})
          for (boolean integrated : new boolean[] {true, false}) {
            options.large(large);
            options.integrated(integrated);
            require(
                options
                    .result()
                    .equals(
                        presets.get((row == 1 ? 1 : 7) + (large ? 2 : 0) + (integrated ? 0 : 1))));
            options.choose(3);
            require(options.result().equals("other:hadal"));
            options.choose(row);
          }
      }
    }
    var filtered = new ArrayList<>(presets);
    filtered.remove(3);
    var limited = new WorldChoices<>(filtered, "minecraft:debug_all_block_states", v -> v);
    require(limited.result() == null && limited.size() == 7);
    for (int i = 0; i < limited.size(); i++) {
      limited.choose(i);
      require(limited.configurable(i) == (i == 4));
      require(filtered.contains(limited.result()));
    }
    require(
        new WorldChoices<>(
                    List.of("terra:beyond", "terra:classic"), "terra:beyond", v -> v)
                .size()
            == 0);
    for (int h : new int[] {180, 230, 240, 300, 450, 1080})
      for (int count : new int[] {0, 1, 6, 12, 83}) {
        var b = WorldChoices.Layout.at(320, h, 132, 96, count);
        require(b.x() >= 0 && b.x() + b.width() <= 320 && b.y() >= 0 && b.y() + b.height() <= h);
        require(b.visible() >= Math.min(1, count) && b.visible() <= count);
      }
  }

  // Keep the parent color buffer, but finish its text before resetting depth.
  static void backdrop() throws Exception {
    ClassNode type = new ClassNode();
    try (var stream = WorldMenuProbe.class.getResourceAsStream("WorldTypeMenu.class")) {
      new ClassReader(stream).accept(type, ClassReader.SKIP_DEBUG);
    }
    var order = new ArrayList<String>();
    for (var method : type.methods) {
      if (!method.name.equals("renderBackground")) continue;
      for (var insn : method.instructions) {
        if (!(insn instanceof MethodInsnNode call)) continue;
        require(!call.name.equals("renderWithTooltip"));
        if (call.name.equals("clear")) {
          var flags = call.getPrevious().getPrevious();
          require(flags instanceof IntInsnNode n && n.operand == 256);
        }
        if (Set.of("render", "flush", "depthMask", "clear", "fill", "panel", "renderOutline")
            .contains(call.name)) order.add(call.name);
      }
    }
    require(
        order.equals(
            List.of(
                "render",
                "flush",
                "depthMask",
                "clear",
                "fill",
                "panel",
                "fill",
                "fill",
                "fill",
                "flush")));
  }

  static void layout(Screen menu) {
    var widgets =
        menu.children().stream()
            .filter(AbstractWidget.class::isInstance)
            .map(AbstractWidget.class::cast)
            .filter(w -> w.visible)
            .toList();
    for (int i = 0; i < widgets.size(); i++) {
      var a = widgets.get(i);
      require(
          a.getX() >= 0
              && a.getY() >= 0
              && a.getRight() <= menu.width
              && a.getBottom() <= menu.height);
      for (var b : widgets.subList(0, i))
        require(
            a.getRight() <= b.getX()
                || b.getRight() <= a.getX()
                || a.getBottom() <= b.getY()
                || b.getBottom() <= a.getY());
    }
  }

  public static void main(String[] args) throws Exception {
    backdrop();
    model();
    try {
      Class.forName("com.ibm.icu.text.ArabicShapingException");
    } catch (ClassNotFoundException absent) {
      System.out.println(
          "WORLD MENU preset and layout checks passed. Widget test skipped because the client ICU4J"
              + " library is absent.");
      return;
    }
    var parent = new Screen(Component.empty()) {};
    parent.width = 320;
    parent.height = 240;
    var anchor = Button.builder(Component.empty(), b -> {}).bounds(5, 55, 150, 20).build();
    var entries = new ArrayList<>(presets.stream().map(WorldMenuProbe::entry).toList());
    for (int i = 0; i < 17; i++) entries.add(entry("other:type_" + i));
    var font =
        new Font(id -> null, false) {
          public int width(FormattedText s) {
            return 88;
          }

          public int width(FormattedCharSequence s) {
            return 88;
          }

          public List<FormattedCharSequence> split(FormattedText s, int w) {
            return List.of(FormattedCharSequence.EMPTY);
          }
        };
    var field = Screen.class.getDeclaredField("font");
    field.setAccessible(true);
    var mountainDefaults = TerrainScreen.defaults(WorldChoices.Family.ASCENSION);
    var mountains = new TerrainScreen(null, new TerrainScreen.Draft(mountainDefaults, 0, true));
    var panel = new MountainScreen(mountains, terra.MountainOptions.DEFAULT);
    field.set(panel, font);
    panel.width = 320;
    panel.height = 180;
    panel.init();
    layout(panel);
    require(mountainDefaults.generation() == 15);
    require(mountainDefaults.shelfIslets() && terra.TerrainOptions.DEFAULT.shelfIslets());
    require(panel.result().untamed().equals(terra.Landforms.OFF));
    require(panel.children().stream().filter(b -> b instanceof Steps).count() == 4);
    var styles = (CycleButton<?>) panel.children().getFirst();
    require(panel.result().style() == terra.MountainStyle.CLASSIC);
    for (var next : List.of(terra.MountainStyle.ROLLING, terra.MountainStyle.BALANCED, terra.MountainStyle.ALPINE, terra.MountainStyle.GRAND, terra.MountainStyle.CLASSIC)) {
      require(styles.mouseScrolled(0, 0, 0, -1));
      require(panel.result().style() == next);
    }
    for (var child : panel.children()) {
      if (child instanceof Steps slider) for (int i = 0; i < 410; i++) slider.keyPressed(263, 0, 0);
      if (child instanceof Checkbox c) c.onPress();
    }
    require(
        panel
            .result()
            .equals(
                new terra.MountainOptions(256, 25, 0, 160, false, false, terra.Landforms.OFF).withStyle(terra.MountainStyle.CLASSIC)));
    mountains.mountains(panel.result());
    var chosen = new ReliefScreen(mountains).result().options();
    var json = com.mojang.serialization.JsonOps.INSTANCE;
    var saved = terra.TerrainOptions.CODEC.encodeStart(json, chosen).getOrThrow();
    var loaded = terra.TerrainOptions.CODEC.parse(json, saved).getOrThrow();
    require(loaded.equals(chosen) && loaded.mountains().orElseThrow().equals(panel.result()));
    require(loaded.shelfIslets());
    var beforeShelf = saved.getAsJsonObject().deepCopy();
    beforeShelf.remove("shelf_islets");
    var prior = terra.TerrainOptions.CODEC.parse(json, beforeShelf).getOrThrow();
    require(!prior.shelfIslets() && !prior.withMountains(panel.result()).shelfIslets());
    require(terra.TerrainOptions.CODEC.encodeStart(json, prior).getOrThrow().equals(beforeShelf));
    require(
        terra.TerrainOptions.CODEC
            .parse(json, new com.google.gson.JsonObject())
            .getOrThrow()
            .mountains()
            .isEmpty());
    require(loaded.mountains().get().alpine() && loaded.mountains().get().living());
    saved.getAsJsonObject().getAsJsonObject("mountains").remove("living");
    var previous = terra.TerrainOptions.CODEC.parse(json, saved).getOrThrow().mountains().get();
    require(previous.alpine() && !previous.living());
    saved.getAsJsonObject().getAsJsonObject("mountains").remove("alpine");
    require(
        !terra.TerrainOptions.CODEC.parse(json, saved).getOrThrow().mountains().get().alpine());
    saved.getAsJsonObject().getAsJsonObject("mountains").addProperty("peak", 501);
    require(terra.TerrainOptions.CODEC.parse(json, saved).error().isPresent());
    for (var child : panel.children())
      if (child instanceof Steps slider) for (int i = 0; i < 410; i++) slider.keyPressed(262, 0, 0);
    require(
        panel
            .result()
            .equals(
                new terra.MountainOptions(
                    500, 175, 200, 500, false, false, terra.Landforms.OFF).withStyle(terra.MountainStyle.CLASSIC)));
    terra.MountainFoundation.verify();
    require(AlpineWeather.start(80, 100, 1, 0, 0) > 80);
    require(AlpineWeather.start(80, 100, 1, 0, 1) < 80);
    require(AlpineWeather.distantStart(.4f, 1, 1, 0, 0) > .4f);
    require(AlpineWeather.distantStart(.4f, 1, 1, 0, 1) < .4f);
    for (int base : new int[] {192, 328, 464}) {
      require(AlpineWeather.haze(base + 2, 192) == 1);
      require(AlpineWeather.haze(base + 24, 192) == 0);
      require(AlpineWeather.opacity(base, 192) == 1);
    }
    for (int mid : new int[] {260, 396}) {
      require(AlpineWeather.opacity(mid, 192) == 0);
      require(AlpineWeather.opacity(mid - .5, 192) == AlpineWeather.opacity(mid + .5, 192));
      require(AlpineWeather.offset(mid + 1, 192) - AlpineWeather.offset(mid - 1, 192) == 136);
    }
    System.out.println("ALPINE cloud transitions, clear air and storm fog passed");
    System.out.println(
        "MOUNTAIN settings bounds, toggles, codec, preview, legacy and layout passed");
    var initial = new TerrainScreen.Draft(terra.TerrainOptions.DEFAULT, 0, true);
    var advanced = new TerrainScreen(null, initial);
    field.set(advanced, font);
    advanced.width = 320;
    advanced.height = 180;
    advanced.init();
    layout(advanced);
    for (int size : new int[] {180, 240, 360}) {
      var atlas = new AtlasScreen(advanced);
      field.set(atlas, font);
      atlas.width = 320;
      atlas.height = size;
      atlas.init();
      layout(atlas);
      for (var widget : atlas.children())
        if (widget instanceof Steps slider) slider.keyPressed(262, 0, 0);
      require(advanced.draft().equals(initial));
    }
    var changed =
        terra.Geology.DEFAULT
            .with(terra.Geology.Field.LANDFORMS, 0)
            .with(terra.Geology.Field.INTENSITY, 200);
    var regionalCode = terra.Geology.CODEC.encodeStart(json, changed).getOrThrow();
    require(terra.Geology.CODEC.parse(json, regionalCode).getOrThrow().equals(changed));
    System.out.println("ATLAS compact and normal layouts, uncommitted controls and codec passed");
    for (int tab = 0; tab < ReliefScreen.TABS.length; tab++) {
      var relief = new ReliefScreen(advanced);
      relief.page(tab);
      field.set(relief, font);
      relief.width = 320;
      relief.height = 180;
      relief.init();
      layout(relief);
      require(relief.result().equals(initial));
      var option =
          relief.children().stream()
              .filter(Steps.class::isInstance)
              .map(Steps.class::cast)
              .findFirst()
              .orElseThrow();
      option.keyPressed(262, 0, 0);
      require(!relief.result().equals(initial));
    }
    require(ReliefScreen.TABS.length == 5);
    var old =
        com.google.gson.JsonParser.parseString(
            "{\"volcanic_islands\":true,\"geology\":{\"mountains\":200,\"detail\":150,\"ruggedness\":65,\"valleys\":160,\"islands\":100,\"faults\":45}}");
    var migrated =
        terra.TerrainOptions.CODEC
            .parse(com.mojang.serialization.JsonOps.INSTANCE, old)
            .getOrThrow();
    require(migrated.geology().get(terra.Geology.Field.FAULTS) == 45);
    require(
        terra.TerrainOptions.CODEC
            .encodeStart(com.mojang.serialization.JsonOps.INSTANCE, migrated)
            .getOrThrow()
            .toString()
            .equals("{\"geology\":{\"faults\":45}}"));
    require(migrated.openings() == 0 && initial.options().openings() == 2);
    var codec = terra.TerrainOptions.CODEC;
    var ops = com.mojang.serialization.JsonOps.INSTANCE;
    var opening =
        advanced.children().stream()
            .filter(CycleButton.class::isInstance)
            .map(CycleButton.class::cast)
            .toList()
            .getLast();
    for (int mode : new int[] {3, 0, 1, 2}) {
      opening.mouseScrolled(0, 0, 0, -1);
      var selected = advanced.draft();
      require(opening.active && selected.options().openings() == mode);
      var encoded = codec.encodeStart(ops, selected.options()).getOrThrow();
      require(encoded.getAsJsonObject().has("surface_openings") == (mode != 0));
      require(codec.parse(ops, encoded).getOrThrow().equals(selected.options()));
      require(new ReliefScreen(advanced).result().equals(selected));
    }
    for (int invalid : new int[] {-1, 4}) {
      var input = new com.google.gson.JsonObject();
      input.addProperty("surface_openings", invalid);
      require(codec.parse(ops, input).error().isPresent());
    }
    var disabled =
        codec
            .parse(
                ops,
                com.google.gson.JsonParser.parseString(
                    "{\"geology\":{\"faults\":0},\"surface_openings\":2}"))
            .getOrThrow();
    var quiet = new TerrainScreen(null, new TerrainScreen.Draft(disabled, 0, true));
    field.set(quiet, font);
    quiet.width = 320;
    quiet.height = 180;
    quiet.init();
    layout(quiet);
    var inactive =
        quiet.children().stream()
            .filter(CycleButton.class::isInstance)
            .map(CycleButton.class::cast)
            .toList()
            .getLast();
    require(
        !inactive.active
            && inactive.getValue().equals(0)
            && quiet.draft().options().openings() == 2);
    System.out.println(
        "OPENINGS four modes, draft, missing field, invalid values and fault toggle passed");
    var dh = new HorizonScreen(null, terra.HorizonOptions.DEFAULT);
    field.set(dh, font);
    dh.width = 320;
    dh.height = 180;
    dh.init();
    layout(dh);
    require(dh.result().equals(terra.HorizonOptions.DEFAULT));
    var oceanLimit =
        dh.children().stream()
            .filter(Checkbox.class::isInstance)
            .map(Checkbox.class::cast)
            .filter(c -> c.getMessage().getString().contains("below Y 0"))
            .findFirst()
            .orElseThrow();
    require(oceanLimit.selected() && oceanLimit.active && !dh.result().enabled());
    oceanLimit.onPress();
    require(!dh.result().oceanFloorLimit() && !dh.result().ocean() && !dh.result().enabled());
    require(new HorizonScreen(null, dh.result()).result().equals(dh.result()));
    oceanLimit.onPress();
    require(dh.result().equals(terra.HorizonOptions.DEFAULT));
    require(
        ReliefScreen.preset(3).size() == 2 && ReliefScreen.preset(5).options().thickness() == 512);
    System.out.println("PRESETS five pages, presets, slider drafts and DH layout passed");
    var sliders =
        advanced.children().stream()
            .filter(Steps.class::isInstance)
            .map(Steps.class::cast)
            .toList();
    var toggles =
        advanced.children().stream()
            .filter(Checkbox.class::isInstance)
            .map(Checkbox.class::cast)
            .toList();
    require(advanced.draft().equals(initial) && toggles.size() == 4 && sliders.size() == 2);
    sliders.get(0).keyPressed(262, 0, 0);
    sliders.get(1).keyPressed(262, 0, 0);
    require(
        advanced.draft().options().frequency() == 105
            && advanced.draft().options().thickness() == 320);
    for (var toggle : toggles) toggle.onPress();
    require(
        !advanced.draft().integrated()
            && !sliders.get(1).active
            && !advanced.draft().options().rivers()
            && !advanced.draft().options().ores()
            && !advanced.draft().options().biomes());
    require(initial.options().equals(terra.TerrainOptions.DEFAULT));
    System.out.println(
        "ADVANCED staged terrain, two sliders, four checkboxes and compact layout passed");
    for (int pass = 0; pass < 8; pass++) {
      var result = new AtomicReference<WorldTypeEntry>();
      var closed = new AtomicInteger();
      var menu =
          new WorldTypeMenu(
              parent, anchor, entries, entries.get(0), result::set, closed::incrementAndGet);
      field.set(menu, font);
      menu.width = parent.width;
      menu.height = parent.height;
      menu.init();
      layout(menu);
      var labels =
          menu.children().stream()
              .filter(StringWidget.class::isInstance)
              .map(StringWidget.class::cast)
              .toList();
      require(labels.size() == 4 && !labels.get(2).visible && !labels.get(3).visible);
      var boxes =
          menu.children().stream()
              .filter(Checkbox.class::isInstance)
              .map(Checkbox.class::cast)
              .toList();
      var buttons =
          menu.children().stream()
              .filter(Button.class::isInstance)
              .map(Button.class::cast)
              .toList();
      var done = buttons.get(buttons.size() - 2);
      require(boxes.size() == 2 && !boxes.get(0).visible && !boxes.get(1).visible);
      menu.setFocused(buttons.get(0));
      require(menu.keyPressed(264, 0, 0) && menu.getFocused() == buttons.get(1));
      buttons.get(1).onPress();
      require(
          boxes.get(0).visible
              && boxes.get(1).visible
              && !boxes.get(0).selected()
              && boxes.get(1).selected());
      layout(menu);
      require(labels.get(2).visible && labels.get(3).visible);
      var coast = labels.get(2).getMessage();
      var nether = labels.get(3).getMessage();
      boxes.get(0).onPress();
      boxes.get(1).onPress();
      require(
          !labels.get(2).getMessage().equals(coast) && !labels.get(3).getMessage().equals(nether));
      layout(menu);
      require(result.get() == null);
      switch (pass) {
        case 0 -> {
          done.onPress();
          require(result.get() == entries.get(4));
        }
        case 1 -> {
          menu.mouseClicked(0, 0, 0);
          require(result.get() == null);
        }
        case 2 -> {
          buttons.getLast().onPress();
          require(result.get() == null);
        }
        case 3 -> {
          require(menu.keyPressed(269, 0, 0));
          require(menu.keyPressed(268, 0, 0) && menu.getFocused() == buttons.getFirst());
          for (int i = 0; i < 30; i++) menu.keyPressed(264, 0, 0);
          ((Button) menu.getFocused()).onPress();
          require(!boxes.get(0).visible);
          done.onPress();
          require(result.get() == entries.getLast());
        }
        case 5 -> {
          require(menu.keyPressed(256, 0, 0));
          require(result.get() == null);
        }
        case 6 -> {
          menu.mouseScrolled(60, 150, 0, -1);
          require(boxes.get(0).visible && boxes.get(0).selected());
          buttons.get(1).onPress();
          require(boxes.get(0).visible && !boxes.get(0).selected() && boxes.get(1).selected());
          layout(menu);
          buttons.get(0).onPress();
          require(boxes.get(0).selected() && !boxes.get(1).selected());
          buttons.get(1).onPress();
          done.onPress();
          require(result.get() == entries.get(7));
        }
        case 7 -> {
          buttons.get(2).onPress();
          boxes.get(0).onPress();
          boxes.get(1).onPress();
          layout(menu);
          done.onPress();
          require(result.get() == entries.get(10));
        }
        case 4 -> {
          buttons.get(0).onPress();
          done.onPress();
          require(result.get() == null);
        }
      }
      require(closed.get() == 1);
    }
    System.out.println(
        "WORLD MENU two independent rows, eight variants, modded entries, filtered presets, layout,"
            + " checkboxes, keyboard, cancel and apply passed");
  }
}
