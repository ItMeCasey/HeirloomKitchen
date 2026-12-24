#!/usr/bin/env python3
"""Writes the 1.20.1 Java from version-1 (written for 1.21.1). Files that differ too much are hand written in
version-1.20.1/src/override and copied over the top."""
import pathlib
import re
import shutil

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCES = [(ROOT / 'version-1/src/main/java', ROOT / 'version-1.20.1/src/main/java'),
           (ROOT / 'version-1/src/dev/java', ROOT / 'version-1.20.1/src/dev/java')]
SHARED = [(ROOT / 'version-1.21.1/src/main/java', ROOT / 'version-1.20.1/src/main/java')]
# from version-1.21.1: these are the same on 1.20.1
SAME = set()
OVERRIDE = ROOT / 'version-1.20.1/src/override'


# constructors and calls that moved: (as written for 1.21.1, as 1.20.1 wants it)
# the item values: name in KitchenContent, type and codec
DATA = {'GRADE': ('Integer', 'Codec.intRange(1, 5)'), 'SEASONED': ('Boolean', 'Codec.BOOL'), 'MADE': ('Long', 'Codec.LONG'),
        'MEAL': ('Meal', 'Meal.CODEC'), 'SOURCE': ('ResourceLocation', 'ResourceLocation.CODEC')}

CALLS = [
    ('Component.Serializer.toJson(row.text(), accessor.getLevel().registryAccess())', 'Component.Serializer.toJson(row.text())'),
    ('Component.Serializer.fromJson(data.getString(KEY), accessor.getLevel().registryAccess())', 'Component.Serializer.fromJson(data.getString(KEY))'),
    ('Comparison.compareData(stack -> stack.get(KitchenContent.MEAL.get()))', 'Comparison.compareNbt()'),
    ('Comparison.compareData(stack -> Sliced.source(stack.getItemStack()))', 'Comparison.compareNbt()'),
    ('CraftingInput.of(', 'com.itmecasey.heirloomkitchen.dev.DevGrid.of('),
    ('stack.set(DataComponents.LORE, new ItemLore(lines));', 'com.itmecasey.heirloomkitchen.version.ItemData.lore(stack, lines);'),
    ('public static final StreamCodec<ByteBuf, Open> CODEC = StreamCodec.composite(\n                BlockPos.STREAM_CODEC, Open::pos, ByteBufCodecs.VAR_INT, Open::station, Open::new);',
     'public static final com.itmecasey.barelycore.api.network.PayloadCodec<Open> CODEC = com.itmecasey.barelycore.api.network.PayloadCodec.of(\n                (buf, open) -> {\n                    buf.writeBlockPos(open.pos());\n                    buf.writeVarInt(open.station());\n                }, buf -> new Open(buf.readBlockPos(), buf.readVarInt()));'),
    ('ItemStack.hashItemAndComponents(stack)', 'java.util.Objects.hash(stack.getItem(), stack.getTag())'),
    ('held.consumeAndReturn(1, player)', 'com.itmecasey.heirloomkitchen.Clamp.consumeAndReturn(held, player)'),
    ('buffer.addVertex(at, x, y, z).setColor(255, 255, 255, 255).setUv(u, v)\n                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, 0.0F, 1.0F, 0.0F);',
     'buffer.vertex(at.pose(), x, y, z).color(255, 255, 255, 255).uv(u, v)\n                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(at.normal(), 0.0F, 1.0F, 0.0F).endVertex();'),
    ('buffer.addVertex(pose.last(), c[0], c[1], z).setColor(color)', 'buffer.vertex(pose.last().pose(), c[0], c[1], z).color(color)'),
    ('.setOverlay(overlay).setLight(light).setNormal(pose.last(), 0.0F, 0.0F, back ? -1.0F : 1.0F);',
     '.overlayCoords(overlay).uv2(light).normal(pose.last().normal(), 0.0F, 0.0F, back ? -1.0F : 1.0F).endVertex();'),
    ('buffer.addVertex(pose.last(), at.at().x, at.at().y, at.at().z).setColor(tint)', 'buffer.vertex(pose.last().pose(), at.at().x, at.at().y, at.at().z).color(tint)'),
    ('.setNormal(pose.last(), face.getStepX(), face.getStepY(), face.getStepZ());', '.normal(pose.last().normal(), face.getStepX(), face.getStepY(), face.getStepZ()).endVertex();'),
    ('.setOverlay(overlay).setLight(light)\n                                .normal', '.overlayCoords(overlay).uv2(light)\n                                .normal'),
    ('buffer.addVertex(at, c[0], c[1], z).setColor(255, 255, 255, 255).setUv(', 'buffer.vertex(at.pose(), c[0], c[1], z).color(255, 255, 255, 255).uv('),
    ('.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, 0.0F, 1.0F, 0.0F);',
     '.overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(at.normal(), 0.0F, 1.0F, 0.0F).endVertex();'),
    ('.setOverlay(overlay).setLight(light)\n                                .setNormal', '.overlayCoords(overlay).uv2(light)\n                                .setNormal'),
    ('new ButtonBlock(Mc.WOOD_SET, 30, base.noCollission().strength(0.5F))', 'new ButtonBlock(base.noCollission().strength(0.5F), Mc.WOOD_SET, 30, true)'),
    ('new PressurePlateBlock(Mc.WOOD_SET, wood.noCollission())', 'new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING, wood.noCollission(), Mc.WOOD_SET)'),
    ('new DoorBlock(Mc.WOOD_SET, wood.noOcclusion())', 'new DoorBlock(wood.noOcclusion(), Mc.WOOD_SET)'),
    ('new TrapDoorBlock(Mc.WOOD_SET, wood.noOcclusion())', 'new TrapDoorBlock(wood.noOcclusion(), Mc.WOOD_SET)'),
    ('(stack, context, flag, lines) ->', '(stack, flag, lines) ->'),
    ('BuiltInRegistries.MOB_EFFECT.getHolder(id).orElseThrow()', 'BuiltInRegistries.MOB_EFFECT.get(id)'),
    ('private static Holder<MobEffect> holder(', 'private static MobEffect holder('),
    ('public boolean applyEffectTick(LivingEntity entity, int amplifier)', 'public void applyEffectTick(LivingEntity entity, int amplifier)'),
    ('public boolean shouldApplyEffectTickThisTick(int remaining, int amplifier)', 'public boolean isDurationEffectTick(int remaining, int amplifier)'),
    ('protected boolean shouldApplyEffectTickThisTick', 'protected boolean isDurationEffectTick'),
    # grades of the other mods are tag values here
    ('            DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(id);\n            if (type != null && stack.get(type) instanceof Integer grade) {',
     '            var tag = stack.getTag();\n            if (tag != null && tag.contains(id.toString())) {\n                int grade = tag.getInt(id.toString());'),
    ('var potion = stack.get(DataComponents.POTION_CONTENTS);\n            return potion != null && potion.is(Potions.WATER);',
     'return net.minecraft.world.item.alchemy.PotionUtils.getPotion(stack) == Potions.WATER;'),
    ('!stack.has(DataComponents.POTION_CONTENTS)', '!(stack.getItem() instanceof net.minecraft.world.item.PotionItem)'),
    ('FoodProperties food = stack.get(DataComponents.FOOD);', 'FoodProperties food = stack.getItem().getFoodProperties();'),
    ('food.nutrition(), food.saturation()', 'food.getNutrition(), food.getNutrition() * food.getSaturationModifier() * 2'),
    ('Sliced.whole(eaten).get(DataComponents.FOOD)', 'Sliced.whole(eaten).getItem().getFoodProperties()'),
    ('raw.effects()', 'raw.getEffects()'),
    ('effect.probability()', 'effect.getSecond()'),
    ('player.addEffect(effect.effect());', 'player.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect.getFirst ()));'),
    ('stack.has(DataComponents.FOOD)', 'stack.isEdible()'),
    ('Recipes.serializer(ChoppingRecipe.CODEC, ChoppingRecipe.STREAM_CODEC)', 'ChoppingRecipe.SERIALIZER_TYPE'),
    ('Recipes.serializer(CookingRecipe.CODEC, CookingRecipe.STREAM_CODEC)', 'CookingRecipe.SERIALIZER'),
    ('Optional<RecipeHolder<ChoppingRecipe>>', 'Optional<ChoppingRecipe>'),
    ('recipe.get().value()', 'recipe.get()'),
    ('new SingleRecipeInput(food)', 'new net.minecraft.world.SimpleContainer(food)'),
    ('RecipeHolder<CookingRecipe> best = null;', 'CookingRecipe best = null;'),
    ('@SuppressWarnings("unchecked")\n                    RecipeHolder<CookingRecipe> found = (RecipeHolder<CookingRecipe>) holder;', 'CookingRecipe found = (CookingRecipe) holder;'),
    ('RecipeHolder<CookingRecipe> recipe;', 'CookingRecipe recipe;'),
    ('holder.id().compareNamespaced', 'holder.getId().compareNamespaced'),
    ('holder.id().toString().compareTo(best.id().toString())', 'holder.getId().toString().compareTo(best.getId().toString())'),
    ('best.value()', 'best'),
    ('best.id()', 'best.getId()'),
    ('.map(RecipeHolder::value)', ''),
    ('recipe.value()', 'recipe'),
    ('var recipe = holder.value();', 'var recipe = holder;'),
    ('.alwaysEdible()', '.alwaysEat()'),
    ('.createItemStack(1, false)', '.createItemStack(1, false)'),
    ('/data/heirloomkitchen/tags/block/', '/data/heirloomkitchen/tags/blocks/'),
    ('ItemStack.hashItemAndComponents(egg)', 'java.util.Objects.hash(egg.getItem(), egg.getTag())'),
    ('MobSpawnType.ignoresLightRequirements(reason)', 'reason == MobSpawnType.SPAWNER'),
    ('new TemptGoal(this, 1.2, this::isFood, false)',
     'new TemptGoal(this, 1.2, net.minecraft.world.item.crafting.Ingredient.of(foodTag(species())), false)'),
    ('buffer.addVertex(at, x, y, z).setColor(color)', 'buffer.vertex(at.pose(), x, y, z).color(color)'),
    ('.setLight(light)\n                .setNormal(at, nx, ny, nz);', '.uv2(light)\n                .normal(at.normal(), nx, ny, nz).endVertex();'),
    ('reloadableRegistries().getLootTable(', 'getLootData().getLootTable('),
    ('player.hasInfiniteMaterials()', 'player.getAbilities().instabuild'),
    ('r.id().getNamespace()', 'r.getId().getNamespace()'),
    ('import net.minecraft.world.entity.SpawnPlacementTypes;', 'import net.minecraft.world.entity.SpawnPlacements;'),
    ('SpawnPlacementTypes.ON_GROUND', 'SpawnPlacements.Type.ON_GROUND'),
    ('net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION', 'null'),
    ('tank.load(input.tag(), input.registries(), "tank");', 'tank.load(input.tag(), "tank");'),
    ('tank.save(output.tag(), output.registries(), "tank");', 'tank.save(output.tag(), "tank");'),
    ('stack.set(DataComponents.LORE, new ItemLore(', 'com.itmecasey.heirloomkitchen.version.ItemData.lore(stack, first('),
    ('filled.set(DataComponents.LORE, new ItemLore(', 'com.itmecasey.heirloomkitchen.version.ItemData.lore(filled, first('),
    ('filled.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(1));',
     'com.itmecasey.heirloomkitchen.version.ItemData.look(filled, 1);'),
    ('posts.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(2));',
     'com.itmecasey.heirloomkitchen.version.ItemData.look(posts, 2);'),
    ('        filled.set(DataComponents.MAX_STACK_SIZE, 1);\n', ''),
    ('.has(net.minecraft.core.component.DataComponents.FOOD)', '.isEdible()'),
    ('.has(net.minecraft.core.component.DataComponents.LORE)', '.getTagElement("display") != null'),
    ('!stack.has(DataComponents.FOOD)', '!stack.isEdible()'),
    ('type.create(level);\n        if (animal', 'type.create(level);\n        if (animal'),
    ('.build(name.toString()));', '.build(name.toString()));'),
    ('.eyeHeight(size.eyeHeight())', ''),
    ('CROP = entity("crop",', 'BiomeTagCondition.register();\n        CROP = entity("crop",'),
    ('getUpdateTag(level.registryAccess())', 'getUpdateTag()'),
    ('Blocks.SHORT_GRASS', 'Blocks.GRASS'),
    ('server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,\n                ResourceLocation.withDefaultNamespace("chests/village/village_plains_house")))',
     'server.getLootData().getLootTable(\n                new ResourceLocation("chests/village/village_plains_house"))'),
    ('new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess())', 'new net.minecraft.network.FriendlyByteBuf(Unpooled.buffer())'),
    ('var tags = server.reloadableRegistries();', 'var tags = server.getLootData();'),
    ('import net.minecraft.network.RegistryFriendlyByteBuf;\n', ''),
    ('Math.ceilDiv(', 'com.itmecasey.heirloomkitchen.Clamp.ceilDiv('),
    ('scraps.removeFirst();', 'scraps.remove(0);'),
    ('ContainerHelper.loadAllItems(input.tag(), items, input.registries());', 'ContainerHelper.loadAllItems(input.tag(), items);'),
    ('ContainerHelper.saveAllItems(output.tag(), items, output.registries());', 'ContainerHelper.saveAllItems(output.tag(), items);'),
    ('public BlockState playerWillDestroy(', 'public void playerWillDestroy('),
    ('return super.playerWillDestroy(level, pos, state, player);', 'super.playerWillDestroy(level, pos, state, player);'),
    ('import net.minecraft.world.item.crafting.SingleRecipeInput;\n', ''),
    ('List<RecipeHolder<?>>', 'List<net.minecraft.world.item.crafting.Recipe<?>>'),
    ('RecipeHolder<?> holder :', 'net.minecraft.world.item.crafting.Recipe<?> holder :'),
    ('import net.minecraft.world.item.crafting.RecipeHolder;\n', ''),
    ('h -> h.id().toString()', 'h -> h.getId().toString()'),
    ('ResourceLocation id = holder.id();', 'ResourceLocation id = holder.getId();'),
    ('holder.value() instanceof', 'holder instanceof'),
    ('.map(holder -> holder.value()).orElse(null)', '.orElse(null)'),
    ('Items.SHORT_GRASS', 'Items.GRASS'),
    ('new TransparentBlock(', 'new net.minecraft.world.level.block.GlassBlock('),
    ('new net.minecraft.world.level.block.TransparentBlock(', 'new net.minecraft.world.level.block.GlassBlock('),
    ('BlockPos.STREAM_CODEC', 'com.itmecasey.barelycore.api.network.PayloadCodec.of((b, p) -> b.writeBlockPos(p), b -> b.readBlockPos())'),
    # null: as if the hand were empty
    ('ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION', 'null'),
    ('ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION', 'InteractionResult.PASS'),
    ('press.saveWithFullMetadata(level.registryAccess()), level.registryAccess());', 'press.saveWithFullMetadata());'),
    ('getUpdateTag(level.registryAccess()), level.registryAccess());', 'getUpdateTag());'),
    ('seen.loadWithComponents(station.getUpdateTag());', 'seen.load(station.getUpdateTag());'),
    ('sent.getUpdateTag(level.registryAccess())', 'sent.getUpdateTag()'),
    (',\n                net.minecraft.server.level.ClientInformation.createDefault());', ');'),
    ('useWithoutItem(level, null, ', 'use(level, fakePlayer(level), InteractionHand.MAIN_HAND, '),
    ('h.id().getNamespace()', 'h.getId().getNamespace()'),
    ('made.add(h.id().getPath());', 'made.add(h.getId().getPath());'),
    ('import net.minecraft.world.item.crafting.CraftingInput;\n', ''),
    ('CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(Content.item("walnut")), cracker));',
     'var input = new net.minecraft.world.inventory.TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {\n'
     '            public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int slot) {\n'
     '                return ItemStack.EMPTY;\n            }\n\n'
     '            public boolean stillValid(net.minecraft.world.entity.player.Player player) {\n'
     '                return false;\n            }\n        }, 2, 1);\n'
     '        input.setItem(0, new ItemStack(Content.item("walnut")));\n        input.setItem(1, cracker);'),
    ('crack.get().value().', 'crack.get().'),
    ('.configured().nutrition()', '.configured().getNutrition()'),
    ('entity.saveWithFullMetadata(level.registryAccess()), level.registryAccess()))', 'entity.saveWithFullMetadata()))'),
    ('.value().assemble(input, level.registryAccess())', '.value().assemble(input, level.registryAccess())'),
    ('new FenceGateBlock(WoodType.OAK, wood)', 'new FenceGateBlock(wood, WoodType.OAK)'),
    ('new ButtonBlock(Game.woodSet(), 30, base.noCollission().strength(0.5F))',
     'new ButtonBlock(base.noCollission().strength(0.5F), Game.woodSet(), 30, true)'),
    ('new PressurePlateBlock(Game.woodSet(), wood.noCollission())',
     'new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING, wood.noCollission(), Game.woodSet())'),
    ('new DoorBlock(Game.woodSet(), wood.noOcclusion())', 'new DoorBlock(wood.noOcclusion(), Game.woodSet())'),
    ('new TrapDoorBlock(Game.woodSet(), wood.noOcclusion())', 'new TrapDoorBlock(wood.noOcclusion(), Game.woodSet())'),
    ('super(wood, properties);', 'super(properties, wood);'),
    ('.eyeHeight(0.5625F)', ''),
    ('stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);',
     'stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));'),
    ('buffer.addVertex(at, c[0], c[1], c[2]).setColor(', 'buffer.vertex(at.pose(), c[0], c[1], c[2]).color('),
    ('.setUv(', '.uv('),
    ('.setOverlay(', '.overlayCoords('),
    ('.setLight(light).setNormal(at, nx, ny, nz);', '.uv2(light).normal(at.normal(), nx, ny, nz).endVertex();'),
]


def sprite_coordinates(text):
    """getU and getV count from 0 to 16 here, from 0 to 1 later."""
    out, done = [], 0
    for found in re.finditer(r'\bsprite\.get[UV]\(', text):
        depth, end = 1, found.end()
        while depth:
            depth += {'(': 1, ')': -1}.get(text[end], 0)
            end += 1
        out.append(text[done:found.end()] + '16 * (' + text[found.end():end - 1] + ')')
        done = end - 1
    return ''.join(out) + text[done:]


def convert(text):
    text = sprite_coordinates(text)
    text = text.replace('net.minecraft.resources.ResourceLocation.parse(', 'new net.minecraft.resources.ResourceLocation(')
    text = text.replace('net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(', 'new net.minecraft.resources.ResourceLocation(')
    for later, here in CALLS:
        text = text.replace(later, here)
    # item components are tag values here: KitchenContent.X holds how to read and write one
    for name in DATA:
        held = r'((?:\w+(?:\((?:[^()]|\([^()]*\))*\))?)(?:\.\w+\((?:[^()]|\([^()]*\))*\))*)'
        text = re.sub(held + r'\.(get|has)\(KitchenContent\.' + name + r'\.get\(\)\)', r'KitchenContent.' + name + r'.\2(\1)', text)
        text = re.sub(held + r'\.getOrDefault\(KitchenContent\.' + name + r'\.get\(\), ', r'KitchenContent.' + name + r'.getOrDefault(\1, ', text)
        text = re.sub(held + r'\.set\(KitchenContent\.' + name + r'\.get\(\), ', r'KitchenContent.' + name + r'.set(\1, ', text)
    # loot tables are known by plain ids here
    text = re.sub(r'ResourceKey\.create\(Registries\.LOOT_TABLE,\s*((?:new )?(?:net\.minecraft\.resources\.)?(?:new )?ResourceLocation(?:\.\w+)?\([^;]*?\))\);', r'\1;', text)
    text = text.replace('ResourceKey<LootTable>', 'ResourceLocation')
    text = re.sub(r'var result = state\.useItemOn\([^;]*;\s*if \(result == null\) \{\s*state\.useWithoutItem\([^;]*;\s*\}',
                  'state.use(level, player, InteractionHand.MAIN_HAND, hit);', text)
    for name, (kind, codec) in DATA.items():
        text = re.sub(r'public static Supplier<DataComponentType<' + kind + r'>> ' + name + ';',
                      'public static final com.itmecasey.heirloomkitchen.version.ItemData<' + kind + '> ' + name + ' =\n'
                      '            new com.itmecasey.heirloomkitchen.version.ItemData<>("' + name.lower() + '", ' + codec + ');', text)
    text = re.sub(r'\n        (' + '|'.join(DATA) + r') = BarelyCoreRegistrations\.register\([^;]*;', '', text)
    # the one line of lore
    text = re.sub(r'ItemData\.lore\((\w+), first\(List\.of\(([^;]*)\)\)\);', r'ItemData.lore(\1, \2);', text, flags=re.S)
    # methods later versions added to the game's classes
    text = re.sub(r'@Override\s*\n(\s*)(public boolean isValidBlockState|public int getMaxStackSize\(ItemStack)', r'\n\1\2', text)
    text = text.replace('ResourceLocation.fromNamespaceAndPath(', 'new ResourceLocation(')
    text = text.replace('ResourceLocation.withDefaultNamespace(', 'new ResourceLocation(')
    text = text.replace('ResourceLocation.parse(', 'new ResourceLocation(')
    text = text.replace('.getFirst()', '.get(0)').replace('Math.clamp(', 'com.itmecasey.heirloomkitchen.Clamp.of(')
    text = text.replace('ItemStack.OPTIONAL_CODEC', 'ItemStack.CODEC').replace('ItemStack.STRICT_CODEC', 'ItemStack.CODEC')
    text = text.replace('isSameItemSameComponents', 'isSameItemSameTags')
    # one use() on this version: null from useItemOn means "as if the hand were empty"
    text = re.sub(r'return super\.useItemOn\(stack, state, level, pos, player, hand, hit\);', 'return null;', text)
    text = text.replace('ItemInteractionResult.', 'InteractionResult.')
    text = re.sub(r'\bItemInteractionResult\b', 'InteractionResult', text)
    text = text.replace('import net.minecraft.world.InteractionResult;\nimport net.minecraft.world.InteractionResult;\n',
                        'import net.minecraft.world.InteractionResult;\n')
    text = re.sub(r'(@Override\s*\n(\s*//[^\n]*\n)?\s*)protected ', r'\1public ', text)
    text = re.sub(r'\b(\w+(?:\.\w+\(\))?)\.consume\(([^;]+?), (player|context\.getPlayer\(\))\);', r'Clamp.consume(\1, \2, \3);', text)
    text = text.replace('getCloneItemStack(LevelReader level,', 'getCloneItemStack(BlockGetter level,')
    text = text.replace('light, OverlayTexture.NO_OVERLAY);\n        if (!boat', 'light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);\n        if (!boat')
    text = text.replace('light, OverlayTexture.NO_OVERLAY);\n        }\n        pose.popPose();\n        super.render', 'light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);\n        }\n        pose.popPose();\n        super.render')
    # network codecs are another class on this version
    text = re.sub(r'\n\s*public static final StreamCodec<[^;]*;', '', text)
    text = re.sub(r'import net\.minecraft\.network\.(codec\.\w+|RegistryFriendlyByteBuf|chat\.ComponentSerialization);\n|import io\.netty\.buffer\.ByteBuf;\n', '', text)
    # no item components on this version; ItemData keeps these in the item's tag
    text = re.sub(r'\n    public static Supplier<DataComponentType<\w+>> \w+;', '', text)
    text = re.sub(r'import (net\.minecraft\.core\.component\.DataComponentType|net\.minecraft\.network\.codec\.ByteBufCodecs);\n', '', text)
    # imports of classes this version lacks, once nothing uses them
    for found in re.findall(r'\nimport (net\.minecraft\.(?:core|world\.item)\.component\.(\w+));', text):
        if not re.search(r'(?<![\w.])' + found[1] + r'\b', text.replace('import ' + found[0] + ';', '')):
            text = text.replace('\nimport ' + found[0] + ';', '')
    if 'void applyEffectTick' in text:
        text = re.sub(r'(void applyEffectTick\([^)]*\) \{.*?)\n            return true;\n', r'\1\n', text, flags=re.S)
    # the tag is kept as written here, so a meal written by hand is put in the same order as a crafted one
    head = 'public Composed(Properties properties) {'
    if head in text:
        text = text.replace(head, '@Override\n        public void verifyTagAfterLoad(net.minecraft.nbt.CompoundTag tag) {\n'
                '            var written = tag.get("heirloomkitchen:meal");\n'
                '            if (written != null) {\n'
                '                Meal.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, written).result()\n'
                '                        .flatMap(meal -> Meal.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, meal).result())\n'
                '                        .ifPresent(sorted -> tag.put("heirloomkitchen:meal", sorted));\n'
                '            }\n        }\n\n        ' + head, 1)
    if 'SelfTest' in text:
        text = text.replace('name[0] + "/recipe/" + name[1]', 'name[0] + "/recipes/" + name[1]')
        text = text.replace('"forge:condition"}', '"conditions"}')
        # recipes are not wrapped in holders, and /give takes a tag
        text = text.replace('holder.id()', 'holder.getId()').replace('holder.value()', 'holder')
        text = text.replace('new SingleRecipeInput(', 'new net.minecraft.world.SimpleContainer(')
        text = text.replace('saveWithFullMetadata(level.registryAccess())', 'saveWithFullMetadata()')
        text = re.sub(r'(BlockEntity\.loadStatic\([^;]*?), level\.registryAccess\(\)\)', r'\1)', text)
        text = re.sub(r'MOB_EFFECT\.getHolder\((.*?)\)\.orElseThrow\(\);', r'MOB_EFFECT.get(\1);', text)
        text = text.replace('net.minecraft.resources.new ResourceLocation(', 'new net.minecraft.resources.ResourceLocation(')
        text = text.replace('level.getServer().reloadableRegistries()', 'level.getServer().getLootData()')
        text = re.sub(r'\n\s*var parser = new net\.minecraft\.commands\.arguments\.item\.ItemParser\(level\.registryAccess\(\)\);', '', text)
        text = text.replace('parser.parse(', 'net.minecraft.commands.arguments.item.ItemParser.parseForItem(\n'
                            '                    net.minecraft.core.registries.BuiltInRegistries.ITEM.asLookup(), ')
        text = text.replace('return new ItemStack(made.item(), 1, made.components());',
                            'ItemStack stack = new ItemStack(made.item());\n        stack.setTag(made.nbt());\n        return stack;')
        text = text.replace('[heirloomkitchen:meal={', "{'heirloomkitchen:meal':{").replace("'minecraft:baked_potato']}]", "'minecraft:baked_potato']}}")
        text = text.replace("[heirloomkitchen:source='minecraft:apple']", "{'heirloomkitchen:source':'minecraft:apple'}")
        # no recipe can ask for item data on this version
        text = re.sub(r'\n\s*// Forge has no ingredient[^\n]*\n\s*if \(DevPlayers\.PLATE_INGREDIENT != null\) \{.*?\n            \}(?=\n        \} catch)', '', text, flags=re.S)
    if 'SelfTest' in text:
        text = text.replace('import net.minecraft.world.item.crafting.CraftingInput;', 'import net.minecraft.world.inventory.CraftingContainer;')
        text = re.sub(r'(?<![\w.])CraftingInput(?= \w)', 'net.minecraft.world.inventory.CraftingContainer', text)
    return use(text)


def use(text):
    """One use() here, calling the two halves the later versions have. Each class that has a half gets its own."""
    if ' useItemOn(ItemStack ' not in text and ' useWithoutItem(BlockState state' not in text:
        return text
    spans = []
    for found in re.finditer(r'\bclass \w+[^{;]*\{', text):
        depth, at = 1, found.end()
        while depth:
            depth += {'{': 1, '}': -1}.get(text[at], 0)
            at += 1
        spans.append((found.end(), at - 1))
    added = []
    for start, end in spans:
        # what this class itself declares, without the classes inside it
        own = text[start:end]
        for inner_start, inner_end in spans:
            if start < inner_start and inner_end < end:
                own = own.replace(text[inner_start:inner_end], '')
        item = ' useItemOn(ItemStack ' in own
        empty = ' useWithoutItem(BlockState state' in own
        if not item and not empty:
            continue
        body = []
        if item:
            body.append('InteractionResult result = useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit);')
            body.append('if (result != null) {\n            return result;\n        }')
        body.append('return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;'
                    if empty else 'return InteractionResult.PASS;')
        added.append((end, '\n    @Override\n    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, '
                      'InteractionHand hand,\n            BlockHitResult hit) {\n        ' + '\n        '.join(body) + '\n    }\n'))
    for end, method in sorted(added, reverse=True):
        text = text[:end].rstrip(' ') + method + text[end:]
    text = re.sub(r'@Override\s*\n\s*(public|protected) (InteractionResult use(ItemOn|WithoutItem)\()', r'private \2', text)
    if 'import net.minecraft.world.InteractionHand;' not in text:
        text = text.replace('import net.minecraft.world.InteractionResult;\n', 'import net.minecraft.world.InteractionHand;\nimport net.minecraft.world.InteractionResult;\n')
    return text


def main():
    for viewer in ('bei', 'jei', 'rei', 'reiforge', 'emi', 'jade', 'smwti'):
        pair = (ROOT / 'version-1/src' / viewer / 'java', ROOT / 'version-1.20.1/src' / viewer / 'java')
        if pair not in SOURCES:
            SOURCES.append(pair)
    for source, out in SOURCES:
        shutil.rmtree(out, ignore_errors=True)
    for source, out in SOURCES + SHARED:
        for path in source.rglob('*.java'):
            if (source, out) in SHARED and path.name not in SAME:
                continue
            target = out / path.relative_to(source)
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text(convert(path.read_text(encoding='utf-8')), encoding='utf-8', newline='\n')
    for path in OVERRIDE.rglob('*.java'):
        parts = path.relative_to(OVERRIDE).parts
        target = ROOT / 'version-1.20.1/src' / parts[0] / 'java' / pathlib.Path(*parts[1:])
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(convert(path.read_text(encoding='utf-8')), encoding='utf-8', newline='\n')


if __name__ == '__main__':
    main()
