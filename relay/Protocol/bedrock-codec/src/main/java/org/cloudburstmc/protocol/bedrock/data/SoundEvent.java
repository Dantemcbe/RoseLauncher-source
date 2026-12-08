package org.cloudburstmc.protocol.bedrock.data;

import java.util.HashMap;
import java.util.Map;

@SuppressWarnings("DeprecatedIsStillUsed")
public enum SoundEvent {
    ITEM_USE_ON("item.use.on"),
    HIT("hit"),
    STEP("step"),
    FLY("fly"),
    JUMP("jump"),
    BREAK("break"),
    PLACE("place"),
    HEAVY_STEP("heavy.step"),
    GALLOP("gallop"),
    FALL("fall"),
    AMBIENT("ambient"),
    AMBIENT_BABY("ambient.baby"),
    AMBIENT_IN_WATER("ambient.in.water"),
    BREATHE("breathe"),
    DEATH("death"),
    DEATH_IN_WATER("death.in.water"),
    DEATH_TO_ZOMBIE("death.to.zombie"),
    HURT("hurt"),
    HURT_IN_WATER("hurt.in.water"),
    MAD("mad"),
    BOOST("boost"),
    BOW("bow"),
    SQUISH_BIG("squish.big"),
    SQUISH_SMALL("squish.small"),
    FALL_BIG("fall.big"),
    FALL_SMALL("fall.small"),
    SPLASH("splash"),
    FIZZ("fizz"),
    FLAP("flap"),
    SWIM("swim"),
    DRINK("drink"),
    EAT("eat"),
    TAKEOFF("takeoff"),
    SHAKE("shake"),
    PLOP("plop"),
    LAND("land"),
    SADDLE("saddle"),
    ARMOR("armor"),
    MOB_ARMOR_STAND_PLACE("mob.armor_stand.place"),
    ADD_CHEST("add.chest"),
    THROW("throw"),
    ATTACK("attack"),
    ATTACK_NODAMAGE("attack.nodamage"),
    ATTACK_STRONG("attack.strong"),
    WARN("warn"),
    SHEAR("shear"),
    MILK("milk"),
    THUNDER("thunder"),
    EXPLODE("explode"),
    FIRE("fire"),
    IGNITE("ignite"),
    FUSE("fuse"),
    STARE("stare"),
    SPAWN("spawn"),
    SHOOT("shoot"),
    BREAK_BLOCK("break.block"),
    LAUNCH("launch"),
    BLAST("blast"),
    LARGE_BLAST("large.blast"),
    TWINKLE("twinkle"),
    REMEDY("remedy"),
    UNFECT("unfect"),
    LEVELUP("levelup"),
    BOW_HIT("bow.hit"),
    BULLET_HIT("bullet.hit"),
    EXTINGUISH_FIRE("extinguish.fire"),
    ITEM_FIZZ("item.fizz"),
    CHEST_OPEN("chest.open"),
    CHEST_CLOSED("chest.closed"),
    SHULKERBOX_OPEN("shulkerbox.open"),
    SHULKERBOX_CLOSED("shulkerbox.closed"),
    ENDERCHEST_OPEN("enderchest.open"),
    ENDERCHEST_CLOSED("enderchest.closed"),
    POWER_ON("power.on"),
    POWER_OFF("power.off"),
    ATTACH("attach"),
    DETACH("detach"),
    DENY("deny"),
    TRIPOD("tripod"),
    POP("pop"),
    DROP_SLOT("drop.slot"),
    NOTE("note"),
    THORNS("thorns"),
    PISTON_IN("piston.in"),
    PISTON_OUT("piston.out"),
    PORTAL("portal"),
    WATER("water"),
    LAVA_POP("lava.pop"),
    LAVA("lava"),
    BURP("burp"),
    BUCKET_FILL_WATER("bucket.fill.water"),
    BUCKET_FILL_LAVA("bucket.fill.lava"),
    BUCKET_EMPTY_WATER("bucket.empty.water"),
    BUCKET_EMPTY_LAVA("bucket.empty.lava"),
    ARMOR_EQUIP_CHAIN("armor.equip_chain"),
    ARMOR_EQUIP_DIAMOND("armor.equip_diamond"),
    ARMOR_EQUIP_GENERIC("armor.equip_generic"),
    ARMOR_EQUIP_GOLD("armor.equip_gold"),
    ARMOR_EQUIP_IRON("armor.equip_iron"),
    ARMOR_EQUIP_LEATHER("armor.equip_leather"),
    ARMOR_EQUIP_ELYTRA("armor.equip_elytra"),
    RECORD_13("record.13"),
    RECORD_CAT("record.cat"),
    RECORD_BLOCKS("record.blocks"),
    RECORD_CHIRP("record.chirp"),
    RECORD_FAR("record.far"),
    RECORD_MALL("record.mall"),
    RECORD_MELLOHI("record.mellohi"),
    RECORD_STAL("record.stal"),
    RECORD_STRAD("record.strad"),
    RECORD_WARD("record.ward"),
    RECORD_11("record.11"),
    RECORD_WAIT("record.wait"),
    STOP_RECORD("record.null"),
    FLOP("flop"),
    ELDERGUARDIAN_CURSE("elderguardian.curse"),
    MOB_WARNING("mob.warning"),
    MOB_WARNING_BABY("mob.warning.baby"),
    TELEPORT("teleport"),
    SHULKER_OPEN("shulker.open"),
    SHULKER_CLOSE("shulker.close"),
    HAGGLE("haggle"),
    HAGGLE_YES("haggle.yes"),
    HAGGLE_NO("haggle.no"),
    HAGGLE_IDLE("haggle.idle"),
    CHORUS_GROW("chorusgrow"),
    CHORUS_DEATH("chorusdeath"),
    GLASS("glass"),
    POTION_BREWED("potion.brewed"),
    CAST_SPELL("cast.spell"),
    PREPARE_ATTACK("prepare.attack"),
    PREPARE_SUMMON("prepare.summon"),
    PREPARE_WOLOLO("prepare.wololo"),
    FANG("fang"),
    CHARGE("charge"),
    CAMERA_TAKE_PICTURE("camera.take_picture"),
    LEASHKNOT_PLACE("leashknot.place"),
    LEASHKNOT_BREAK("leashknot.break"),
    GROWL("growl"),
    WHINE("whine"),
    PANT("pant"),
    PURR("purr"),
    PURREOW("purreow"),
    DEATH_MIN_VOLUME("death.min.volume"),
    DEATH_MID_VOLUME("death.mid.volume"),
    IMITATE_BLAZE("imitate.blaze"),
    IMITATE_CAVE_SPIDER("imitate.cave_spider"),
    IMITATE_CREEPER("imitate.creeper"),
    IMITATE_ELDER_GUARDIAN("imitate.elder_guardian"),
    IMITATE_ENDER_DRAGON("imitate.ender_dragon"),
    IMITATE_ENDERMAN("imitate.enderman"),
    IMITATE_ENDERMITE("imitate.endermite"),
    IMITATE_EVOCATION_ILLAGER("imitate.evocation_illager"),
    IMITATE_GHAST("imitate.ghast"),
    IMITATE_HUSK("imitate.husk"),



    IMITATE_ILLUSION_ILLAGER("undefined"),
    IMITATE_MAGMA_CUBE("imitate.magma_cube"),
    IMITATE_POLAR_BEAR("imitate.polar_bear"),
    IMITATE_SHULKER("imitate.shulker"),
    IMITATE_SILVERFISH("imitate.silverfish"),
    IMITATE_SKELETON("imitate.skeleton"),
    IMITATE_SLIME("imitate.slime"),
    IMITATE_SPIDER("imitate.spider"),
    IMITATE_STRAY("imitate.stray"),
    IMITATE_VEX("imitate.vex"),
    IMITATE_VINDICATION_ILLAGER("imitate.vindication_illager"),
    IMITATE_WITCH("imitate.witch"),
    IMITATE_WITHER("imitate.wither"),
    IMITATE_WITHER_SKELETON("imitate.wither_skeleton"),
    IMITATE_WOLF("imitate.wolf"),
    IMITATE_ZOMBIE("imitate.zombie"),
    IMITATE_ZOMBIE_PIGMAN("imitate.zombie_pigman"),
    IMITATE_ZOMBIE_VILLAGER("imitate.zombie_villager"),
    BLOCK_END_PORTAL_FRAME_FILL("block.end_portal_frame.fill"),
    BLOCK_END_PORTAL_SPAWN("block.end_portal.spawn"),
    RANDOM_ANVIL_USE("random.anvil_use"),
    BOTTLE_DRAGONBREATH("bottle.dragonbreath"),
    PORTAL_TRAVEL("portal.travel"),
    ITEM_TRIDENT_HIT("item.trident.hit"),
    ITEM_TRIDENT_RETURN("item.trident.return"),
    ITEM_TRIDENT_RIPTIDE_1("item.trident.riptide_1"),
    ITEM_TRIDENT_RIPTIDE_2("item.trident.riptide_2"),
    ITEM_TRIDENT_RIPTIDE_3("item.trident.riptide_3"),
    ITEM_TRIDENT_THROW("item.trident.throw"),
    ITEM_TRIDENT_THUNDER("item.trident.thunder"),
    ITEM_TRIDENT_HIT_GROUND("item.trident.hit_ground"),
    DEFAULT("default"),
    ELEMENT_CONSTRUCTOR_OPEN("elemconstruct.open"),
    FLETCHING_TABLE_USE("block.fletching_table.use"),
    ICE_BOMB_HIT("icebomb.hit"),
    BALLOON_POP("balloonpop"),
    LT_REACTION_ICE_BOMB("lt.reaction.icebomb"),
    LT_REACTION_BLEACH("lt.reaction.bleach"),
    LT_REACTION_E_PASTE("lt.reaction.epaste"),
    LT_REACTION_E_PASTE2("lt.reaction.epaste2"),
    LT_REACTION_FERTILIZER("lt.reaction.fertilizer"),
    LT_REACTION_FIREBALL("lt.reaction.fireball"),
    LT_REACTION_MG_SALT("lt.reaction.mgsalt"),
    LT_REACTION_MISC_FIRE("lt.reaction.miscfire"),
    LT_REACTION_FIRE("lt.reaction.fire"),
    LT_REACTION_MISC_EXPLOSION("lt.reaction.miscexplosion"),
    LT_REACTION_MISC_MYSTICAL("lt.reaction.miscmystical"),
    LT_REACTION_MISC_MYSTICAL2("lt.reaction.miscmystical2"),
    LT_REACTION_PRODUCT("lt.reaction.product"),
    SPARKLER_USE("sparkler.use"),
    GLOWSTICK_USE("glowstick.use"),
    SPARKLER_ACTIVE("sparkler.active"),
    CONVERT_TO_DROWNED("convert_to_drowned"),
    BUCKET_FILL_FISH("bucket.fill.fish"),
    BUCKET_EMPTY_FISH("bucket.empty.fish"),
    BUBBLE_UP("bubble.up"),
    BUBBLE_DOWN("bubble.down"),
    BUBBLE_POP("bubble.pop"),
    BUBBLE_UP_INSIDE("bubble.upinside"),
    BUBBLE_DOWN_INSIDE("bubble.downinside"),
    BABY_HURT("hurt.baby"),
    BABY_DEATH("death.baby"),
    BABY_STEP("step.baby"),



    BABY_SPAWN("undefined"),
    BORN("born"),
    BLOCK_TURTLE_EGG_BREAK("block.turtle_egg.break"),
    BLOCK_TURTLE_EGG_CRACK("block.turtle_egg.crack"),
    BLOCK_TURTLE_EGG_HATCH("block.turtle_egg.hatch"),
    TURTLE_LAY_EGG("lay_egg"),
    BLOCK_TURTLE_EGG_ATTACK("block.turtle_egg.attack"),
    BEACON_ACTIVATE("beacon.activate"),
    BEACON_AMBIENT("beacon.ambient"),
    BEACON_DEACTIVATE("beacon.deactivate"),
    BEACON_POWER("beacon.power"),
    CONDUIT_ACTIVATE("conduit.activate"),
    CONDUIT_AMBIENT("conduit.ambient"),
    CONDUIT_ATTACK("conduit.attack"),
    CONDUIT_DEACTIVATE("conduit.deactivate"),
    CONDUIT_SHORT("conduit.short"),
    SWOOP("swoop"),
    BLOCK_BAMBOO_SAPLING_PLACE("block.bamboo_sapling.place"),
    PRE_SNEEZE("presneeze"),
    SNEEZE("sneeze"),
    AMBIENT_TAME("ambient.tame"),
    SCARED("scared"),
    BLOCK_SCAFFOLDING_CLIMB("block.scaffolding.climb"),
    CROSSBOW_LOADING_START("crossbow.loading.start"),
    CROSSBOW_LOADING_MIDDLE("crossbow.loading.middle"),
    CROSSBOW_LOADING_END("crossbow.loading.end"),
    CROSSBOW_SHOOT("crossbow.shoot"),
    CROSSBOW_QUICK_CHARGE_START("crossbow.quick_charge.start"),
    CROSSBOW_QUICK_CHARGE_MIDDLE("crossbow.quick_charge.middle"),
    CROSSBOW_QUICK_CHARGE_END("crossbow.quick_charge.end"),
    AMBIENT_AGGRESSIVE("ambient.aggressive"),
    AMBIENT_WORRIED("ambient.worried"),
    CANT_BREED("cant_breed"),
    SHIELD_BLOCK("item.shield.block"),
    LECTERN_BOOK_PLACE("item.book.put"),
    GRINDSTONE_USE("block.grindstone.use"),
    BELL("block.bell.hit"),
    CAMPFIRE_CRACKLE("block.campfire.crackle"),
    SWEET_BERRY_BUSH_HURT("block.sweet_berry_bush.hurt"),
    SWEET_BERRY_BUSH_PICK("block.sweet_berry_bush.pick"),
    ROAR("roar"),
    STUN("stun"),
    CARTOGRAPHY_TABLE_USE("block.cartography_table.use"),
    STONECUTTER_USE("block.stonecutter.use"),
    COMPOSTER_EMPTY("block.composter.empty"),
    COMPOSTER_FILL("block.composter.fill"),
    COMPOSTER_FILL_LAYER("block.composter.fill_success"),
    COMPOSTER_READY("block.composter.ready"),
    BARREL_OPEN("block.barrel.open"),
    BARREL_CLOSE("block.barrel.close"),
    RAID_HORN("raid.horn"),
    LOOM_USE("block.loom.use"),
    AMBIENT_IN_RAID("ambient.in.raid"),
    UI_CARTOGRAPHY_TABLE_USE("ui.cartography_table.take_result"),
    UI_STONECUTTER_USE("ui.stonecutter.take_result"),
    UI_LOOM_USE("ui.loom.take_result"),
    SMOKER_USE("block.smoker.smoke"),
    BLAST_FURNACE_USE("block.blastfurnace.fire_crackle"),
    SMITHING_TABLE_USE("block.smithing_table.use"),
    SCREECH("screech"),
    SLEEP("sleep"),
    FURNACE_USE("block.furnace.lit"),
    MOOSHROOM_CONVERT("convert_mooshroom"),
    MILK_SUSPICIOUSLY("milk_suspiciously"),
    CELEBRATE("celebrate"),
    JUMP_PREVENT("jump.prevent"),
    AMBIENT_POLLINATE("ambient.pollinate"),
    BEEHIVE_DRIP("block.beehive.drip"),
    BEEHIVE_ENTER("block.beehive.enter"),
    BEEHIVE_EXIT("block.beehive.exit"),
    BEEHIVE_WORK("block.beehive.work"),
    BEEHIVE_SHEAR("block.beehive.shear"),
    HONEYBOTTLE_DRINK("drink.honey"),
    AMBIENT_CAVE("ambient.cave"),
    RETREAT("retreat"),
    CONVERT_TO_ZOMBIFIED("converted_to_zombified"),
    ADMIRE("admire"),
    STEP_LAVA("step_lava"),
    TEMPT("tempt"),
    PANIC("panic"),
    ANGRY("angry"),
    AMBIENT_WARPED_FOREST("ambient.warped_forest.mood"),
    AMBIENT_SOULSAND_VALLEY("ambient.soulsand_valley.mood"),
    AMBIENT_NETHER_WASTES("ambient.nether_wastes.mood"),
    AMBIENT_BASALT_DELTAS("ambient.basalt_deltas.mood"),
    AMBIENT_CRIMSON_FOREST("ambient.crimson_forest.mood"),
    RESPAWN_ANCHOR_CHARGE("respawn_anchor.charge"),
    RESPAWN_ANCHOR_DEPLETE("respawn_anchor.deplete"),
    RESPAWN_ANCHOR_SET_SPAWN("respawn_anchor.set_spawn"),
    RESPAWN_ANCHOR_AMBIENT("respawn_anchor.ambient"),
    SOUL_ESCAPE_QUIET("particle.soul_escape.quiet"),
    SOUL_ESCAPE_LOUD("particle.soul_escape.loud"),
    RECORD_PIGSTEP("record.pigstep"),
    LINK_COMPASS_TO_LODESTONE("lodestone_compass.link_compass_to_lodestone"),
    USE_SMITHING_TABLE("smithing_table.use"),
    EQUIP_NETHERITE("armor.equip_netherite"),
    AMBIENT_LOOP_WARPED_FOREST("ambient.warped_forest.loop"),
    AMBIENT_LOOP_SOULSAND_VALLEY("ambient.soulsand_valley.loop"),
    AMBIENT_LOOP_NETHER_WASTES("ambient.nether_wastes.loop"),
    AMBIENT_LOOP_BASALT_DELTAS("ambient.basalt_deltas.loop"),
    AMBIENT_LOOP_CRIMSON_FOREST("ambient.crimson_forest.loop"),
    AMBIENT_ADDITION_WARPED_FOREST("ambient.warped_forest.additions"),
    AMBIENT_ADDITION_SOULSAND_VALLEY("ambient.soulsand_valley.additions"),
    AMBIENT_ADDITION_NETHER_WASTES("ambient.nether_wastes.additions"),
    AMBIENT_ADDITION_BASALT_DELTAS("ambient.basalt_deltas.additions"),
    AMBIENT_ADDITION_CRIMSON_FOREST("ambient.crimson_forest.additions"),
    SCULK_SENSOR_POWER_ON("power.on.sculk_sensor"),
    SCULK_SENSOR_POWER_OFF("power.off.sculk_sensor"),
    BUCKET_FILL_POWDER_SNOW("bucket.fill.powder_snow"),
    BUCKET_EMPTY_POWDER_SNOW("bucket.empty.powder_snow"),
    POINTED_DRIPSTONE_CAULDRON_DRIP_WATER("cauldron_drip.lava.pointed_dripstone"),
    POINTED_DRIPSTONE_CAULDRON_DRIP_LAVA("cauldron_drip.water.pointed_dripstone"),
    POINTED_DRIPSTONE_DRIP_WATER("drip.lava.pointed_dripstone"),
    POINTED_DRIPSTONE_DRIP_LAVA("drip.water.pointed_dripstone"),
    CAVE_VINES_PICK_BERRIES("pick_berries.cave_vines"),
    BIG_DRIPLEAF_TILT_DOWN("tilt_down.big_dripleaf"),
    BIG_DRIPLEAF_TILT_UP("tilt_up.big_dripleaf"),
    COPPER_WAX_ON("copper.wax.on"),
    COPPER_WAX_OFF("copper.wax.off"),
    SCRAPE("scrape"),
    PLAYER_HURT_DROWN("mob.player.hurt_drown"),
    PLAYER_HURT_ON_FIRE("mob.player.hurt_on_fire"),
    PLAYER_HURT_FREEZE("mob.player.hurt_freeze"),
    USE_SPYGLASS("item.spyglass.use"),
    STOP_USING_SPYGLASS("item.spyglass.stop_using"),
    AMETHYST_BLOCK_CHIME("chime.amethyst_block"),
    AMBIENT_SCREAMER("ambient.screamer"),
    HURT_SCREAMER("hurt.screamer"),
    DEATH_SCREAMER("death.screamer"),
    MILK_SCREAMER("milk.screamer"),
    JUMP_TO_BLOCK("jump_to_block"),
    PRE_RAM("pre_ram"),
    PRE_RAM_SCREAMER("pre_ram.screamer"),
    RAM_IMPACT("ram_impact"),
    RAM_IMPACT_SCREAMER("ram_impact.screamer"),
    SQUID_INK_SQUIRT("squid.ink_squirt"),
    GLOW_SQUID_INK_SQUIRT("glow_squid.ink_squirt"),
    CONVERT_TO_STRAY("convert_to_stray"),
    CAKE_ADD_CANDLE("cake.add_candle"),
    EXTINGUISH_CANDLE("extinguish.candle"),
    AMBIENT_CANDLE("ambient.candle"),
    BLOCK_CLICK("block.click"),
    BLOCK_CLICK_FAIL("block.click.fail"),
    SCULK_CATALYST_BLOOM("block.sculk_catalyst.bloom"),
    SCULK_SHRIEKER_SHRIEK("block.sculk_shrieker.shriek"),
    WARDEN_NEARBY_CLOSE("nearby_close"),
    WARDEN_NEARBY_CLOSER("nearby_closer"),
    WARDEN_NEARBY_CLOSEST("nearby_closest"),
    WARDEN_SLIGHTLY_ANGRY("agitated"),
    RECORD_OTHERSIDE("record.otherside"),
    TONGUE("tongue"),
    CRACK_IRON_GOLEM("irongolem.crack"),
    REPAIR_IRON_GOLEM("irongolem.repair"),
    LISTENING("listening"),
    HEARTBEAT("heartbeat"),
    HORN_BREAK("horn_break"),



    SCULK_PLACE("undefined"),
    SCULK_SPREAD("block.sculk.spread"),
    SCULK_CHARGE("charge.sculk"),
    SCULK_SENSOR_PLACE("block.sculk_sensor.place"),
    SCULK_SHRIEKER_PLACE("block.sculk_shrieker.place"),
    GOAT_CALL_0("horn_call0"),
    GOAT_CALL_1("horn_call1"),
    GOAT_CALL_2("horn_call2"),
    GOAT_CALL_3("horn_call3"),
    GOAT_CALL_4("horn_call4"),
    GOAT_CALL_5("horn_call5"),
    GOAT_CALL_6("horn_call6"),
    GOAT_CALL_7("horn_call7"),



    GOAT_CALL_8("undefined"),



    GOAT_CALL_9("undefined"),



    GOAT_HARMONY_0("undefined"),



    GOAT_HARMONY_1("undefined"),



    GOAT_HARMONY_2("undefined"),



    GOAT_HARMONY_3("undefined"),



    GOAT_HARMONY_4("undefined"),



    GOAT_HARMONY_5("undefined"),



    GOAT_HARMONY_6("undefined"),



    GOAT_HARMONY_7("undefined"),



    GOAT_HARMONY_8("undefined"),



    GOAT_HARMONY_9("undefined"),



    GOAT_MELODY_0("undefined"),



    GOAT_MELODY_1("undefined"),



    GOAT_MELODY_2("undefined"),



    GOAT_MELODY_3("undefined"),



    GOAT_MELODY_4("undefined"),



    GOAT_MELODY_5("undefined"),



    GOAT_MELODY_6("undefined"),



    GOAT_MELODY_7("undefined"),



    GOAT_MELODY_8("undefined"),



    GOAT_MELODY_9("undefined"),



    GOAT_BASS_0("undefined"),



    GOAT_BASS_1("undefined"),



    GOAT_BASS_2("undefined"),



    GOAT_BASS_3("undefined"),



    GOAT_BASS_4("undefined"),



    GOAT_BASS_5("undefined"),



    GOAT_BASS_6("undefined"),



    GOAT_BASS_7("undefined"),



    GOAT_BASS_8("undefined"),



    GOAT_BASS_9("undefined"),
    IMITATE_WARDEN("imitate.warden"),
    LISTENING_ANGRY("listening_angry"),
    ITEM_GIVEN("item_given"),
    ITEM_TAKEN("item_taken"),
    DISAPPEARED("disappeared"),
    REAPPEARED("reappeared"),
    FROGSPAWN_HATCHED("block.frog_spawn.hatch"),
    LAY_SPAWN("lay_spawn"),
    FROGSPAWN_BREAK("block.frog_spawn.break"),
    SONIC_BOOM("sonic_boom"),
    SONIC_CHARGE("sonic_charge"),
    ITEM_THROWN("item_thrown"),
    RECORD_5("record.5"),
    CONVERT_TO_FROG("convert_to_frog"),
    MILK_DRINK("drink.milk"),



    RECORD_PLAYING("undefined"),
    ENCHANTING_TABLE_USE("block.enchanting_table.use"),
    BUNDLE_DROP_CONTENTS("bundle.drop_contents"),
    BUNDLE_INSERT("bundle.insert"),
    BUNDLE_REMOVE_ONE("bundle.remove_one"),



    PRESSURE_PLATE_CLICK_OFF("pressure_plate.click_off"),
    PRESSURE_PLATE_CLICK_ON("pressure_plate.click_on"),
    BUTTON_CLICK_OFF("button.click_off"),
    BUTTON_CLICK_ON("button.click_on"),
    DOOR_OPEN("door.open"),
    DOOR_CLOSE("door.close"),
    TRAPDOOR_OPEN("trapdoor.open"),
    TRAPDOOR_CLOSE("trapdoor.close"),
    FENCE_GATE_OPEN("fence_gate.open"),
    FENCE_GATE_CLOSE("fence_gate.close"),



    INSERT("insert"),



    PICKUP("pickup"),



    INSERT_ENCHANTED("insert_enchanted"),



    PICKUP_ENCHANTED("pickup_enchanted"),



    BRUSH("brush"),



    BRUSH_COMPLETED("brush_completed"),



    SHATTER_DECORATED_POT("shatter_pot"),



    BREAK_DECORATED_POD("break_pot"),



    SNIFFER_EGG_CRACK("block.sniffer_egg.crack"),



    SNIFFER_EGG_HATCHED("block.sniffer_egg.hatch"),



    WAXED_SIGN_INTERACT_FAIL("block.sign.waxed_interact_fail"),



    RECORD_RELIC("record.relic"),



    BUMP("note.bass"),



    PUMPKIN_CARVE("pumpkin.carve"),



    CONVERT_HUSK_TO_ZOMBIE("mob.husk.convert_to_zombie"),



    PIG_DEATH("mob.pig.death"),



    HOGLIN_CONVERT_TO_ZOMBIE("mob.hoglin.converted_to_zombified"),



    AMBIENT_UNDERWATER_ENTER("ambient.underwater.enter"),



    AMBIENT_UNDERWATER_EXIT("ambient.underwater.exit"),



    BOTTLE_FILL("bottle.fill"),



    BOTTLE_EMPTY("bottle.empty"),



    CRAFTER_CRAFT("crafter.craft"),



    CRAFTER_FAILED("crafter.fail"),



    CRAFTER_DISABLE_SLOT("crafter.disable_slot"),



    DECORATED_POT_INSERT("block.decorated_pot.insert"),



    DECORATED_POT_INSERT_FAILED("block.decorated_pot.insert_fail"),



    COPPER_BULB_ON("block.copper_bulb.turn_on"),



    COPPER_BULB_OFF("block.copper_bulb.turn_off"),



    TRIAL_SPAWNER_OPEN_SHUTTER("trial_spawner.open_shutter"),



    TRIAL_SPAWNER_EJECT_ITEM("trial_spawner.eject_item"),



    TRIAL_SPAWNER_DETECT_PLAYER("trial_spawner.detect_player"),



    TRIAL_SPAWNER_SPAWN_MOB("trial_spawner.spawn_mob"),



    TRIAL_SPAWNER_CLOSE_SHUTTER("trial_spawner.close_shutter"),



    TRIAL_SPAWNER_AMBIENT("trial_spawner.ambient"),



    AMBIENT_IN_AIR("ambient.in.air"),



    WIND_BURST("breeze_wind_charge.burst"),



    IMITATE_BREEZE("imitate.breeze"),



    ARMADILLO_BRUSH("mob.armadillo.brush"),



    ARMADILLO_SCUTE_DROP("mob.armadillo.scute_drop"),



    EQUIP_WOLF("armor.equip_wolf"),



    UNEQUIP_WOLF("armor.unequip_wolf"),



    REFLECT("reflect"),



    VAULT_OPEN_SHUTTER("vault.open_shutter"),



    VAULT_CLOSE_SHUTTER("vault.close_shutter"),



    VAULT_EJECT_ITEM("vault.eject_item"),



    VAULT_INSERT_ITEM("vault.insert_item"),



    VAULT_INSERT_ITEM_FAIL("vault.insert_item_fail"),



    VAULT_AMBIENT("vault.ambient"),



    VAULT_ACTIVATE("vault.activate"),



    VAULT_DEACTIVATE("vault.deactivate"),



    HURT_REDUCED("hurt.reduced"),



    WIND_CHARGE_BURST("wind_charge.burst"),



    ARMOR_CRACK_WOLF("armor.crack_wolf"),



    ARMOR_BREAK_WOLF("armor.break_wolf"),



    ARMOR_REPAIR_WOLF("armor.repair_wolf"),



    MACE_SMASH_AIR("mace.smash_air"),



    MACE_SMASH_GROUND("mace.smash_ground"),



    MACE_SMASH_HEAVY_GROUND("mace.heavy_smash_ground"),



    TRIAL_SPAWNER_CHARGE_ACTIVATE("trial_spawner.charge_activate"),



    TRIAL_SPAWNER_AMBIENT_OMINOUS("trial_spawner.ambient_ominous"),



    OMINOUS_ITEM_SPAWNER_SPAWN_ITEM("ominous_item_spawner.spawn_item"),



    OMINOUS_BOTTLE_END_USE("ominous_bottle.end_use"),



    OMINOUS_ITEM_SPAWNER_SPAWN_ITEM_BEGIN("ominous_item_spawner.spawn_item_begin"),



    APPLY_EFFECT_BAD_OMEN("apply_effect.bad_omen"),



    APPLY_EFFECT_RAID_OMEN("apply_effect.raid_omen"),



    APPLY_EFFECT_TRIAL_OMEN("apply_effect.trial_omen"),



    OMINOUS_ITEM_SPAWNER_ABOUT_TO_SPAWN_ITEM("ominous_item_spawner.about_to_spawn_item"),



    RECORD_CREATOR("record.creator"),



    RECORD_CREATOR_MUSIC_BOX("record.creator_music_box"),



    RECORD_PRECIPICE("record.precipice"),



    IMITATE_BOGGED("imitate.bogged"),



    VAULT_REJECT_REWARDED_PLAYER("vault.reject_rewarded_player"),



    IMITATE_DROWNED("imitate.drowned"),



    BUNDLE_INSERT_FAILED("bundle.insert_fail"),



    IMITATE_CREAKING("imitate.creaking"),



    SPONGE_ABSORB("sponge.absorb"),



    BLOCK_CREAKING_HEART_TRAIL("block.creaking_heart.trail"),



    CREAKING_HEART_SPAWN("creaking_heart_spawn"),



    ACTIVATE("activate"),



    DEACTIVATE("deactivate"),



    FREEZE("freeze"),



    UNFREEZE("unfreeze"),



    OPEN("open"),



    OPEN_LONG("open_long"),



    CLOSE("close"),



    CLOSE_LONG("close_long"),



    IMITATE_PHANTOM("imitate.phantom"),



    IMITATE_ZOGLIN("imitate.zoglin"),



    IMITATE_GUARDIAN("imitate.guardian"),



    IMITATE_RAVAGER("imitate.ravager"),



    IMITATE_PILLAGER("imitate.pillager"),



    PLACE_IN_WATER("place_in_water"),



    STATE_CHANGE("state_change"),



    IMITATE_HAPPY_GHAST("imitate.happy_ghast"),



    UNEQUIP_GENERIC("armor.unequip_generic"),



    RECORD_TEARS("record.tears"),



    THE_END_LIGHT_FLASH("ambient.weather.the_end_light_flash"),



    LEAD_LEASH("lead.leash"),



    LEAD_UNLEASH("lead.unleash"),



    LEAD_BREAK("lead.break"),



    UNSADDLE("unsaddle"),



    RECORD_LAVA_CHICKEN("record.lava_chicken"),



    EQUIP_COPPER("armor.equip_copper"),



    PLACE_ITEM("place_item"),



    SINGLE_ITEM_SWAP("single_swap"),



    MULTI_ITEM_SWAP("multi_swap"),



    LUNGE_1("item.enchant.lunge1"),



    LUNGE_2("item.enchant.lunge2"),



    LUNGE_3("item.enchant.lunge3"),



    ATTACK_CRITICAL("attack.critical"),



    SPEAR_ATTACK_HIT("item.spear.attack_hit"),



    SPEAR_ATTACK_MISS("item.spear.attack_miss"),



    WOODEN_SPEAR_ATTACK_HIT("item.wooden_spear.attack_hit"),



    WOODEN_SPEAR_ATTACK_MISS("item.wooden_spear.attack_miss"),



    IMITATE_PARCHED("imitate.parched"),



    IMITATE_CAMEL_HUSK("imitate.camel_husk"),



    SPEAR_USE("item.spear.use"),



    WOODEN_SPEAR_USE("item.wooden_spear.use"),



    SADDLE_IN_WATER("saddle_in_water"),



    STONE_SPEAR_ATTACK_HIT("item.stone_spear.attack_hit"),



    IRON_SPEAR_ATTACK_HIT("item.iron_spear.attack_hit"),



    COPPER_SPEAR_ATTACK_HIT("item.copper_spear.attack_hit"),



    GOLDEN_SPEAR_ATTACK_HIT("item.golden_spear.attack_hit"),



    DIAMOND_SPEAR_ATTACK_HIT("item.diamond_spear.attack_hit"),



    NETHERITE_SPEAR_ATTACK_HIT("item.netherite_spear.attack_hit"),



    STONE_SPEAR_ATTACK_MISS("item.stone_spear.attack_miss"),



    IRON_SPEAR_ATTACK_MISS("item.iron_spear.attack_miss"),



    COPPER_SPEAR_ATTACK_MISS("item.copper_spear.attack_miss"),



    GOLDEN_SPEAR_ATTACK_MISS("item.golden_spear.attack_miss"),



    DIAMOND_SPEAR_ATTACK_MISS("item.diamond_spear.attack_miss"),



    NETHERITE_SPEAR_ATTACK_MISS("item.netherite_spear.attack_miss"),



    STONE_SPEAR_USE("item.stone_spear.use"),



    IRON_SPEAR_USE("item.iron_spear.use"),



    COPPER_SPEAR_USE("item.copper_spear.use"),



    GOLDEN_SPEAR_USE("item.golden_spear.use"),



    DIAMOND_SPEAR_USE("item.diamond_spear.use"),



    NETHERITE_SPEAR_USE("item.netherite_spear.use"),



    PAUSE_GROWTH("pause_growth"),



    RESET_GROWTH("reset_growth"),



    PUSHED_BY_PLAYER("pushed_by_player"),



    BOUNCE("bounce"),



    SLIME_LANDING("slime_landing"),



    ABSORB_BLOCK("absorb_block"),



    EJECT_BLOCK("eject_block"),



    GEYSER_ERUPTION_START("geyser_eruption_start"),



    GEYSER_ERUPTION_ACTIVE("geyser_eruption_active"),



    RECORD_BOUNCE("record.bounce"),



    BUCKET_FILL_LAND_ANIMAL("bucket.fill.land_animal"),



    BUCKET_EMPTY_LAND_ANIMAL("bucket.empty.land_animal"),



    GEYSER_CONTINUOUS_ERUPTION_START("geyser_continuous_eruption_start"),



    GEYSER_CONTINUOUS_ERUPTION_ACTIVE("geyser_continuous_eruption_active"),



    MOUNT("mount"),



    DISMOUNT("dismount"),



    STRAW_BED_BREAK_LEAVE("straw_bed.break_leave"),
    UNDEFINED("undefined");

    private static final Map<String, SoundEvent> serializeNames = new HashMap<>(values().length, 1);
    static {
        for (SoundEvent value : values()) {
            serializeNames.put(value.getSerializeName(), value);
        }
    }

    private final String serializeName;

    SoundEvent(String serializeName) {
        this.serializeName = serializeName;
    }

    public String getSerializeName() {
        return this.serializeName;
    }

    public static SoundEvent fromName(String serializeName) {
        return serializeNames.get(serializeName);
    }
}
