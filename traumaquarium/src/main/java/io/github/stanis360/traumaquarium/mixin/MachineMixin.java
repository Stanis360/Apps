package io.github.stanis360.traumaquarium.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Leere Hülle: Sie nennt nur die Anlagen, in die {@link io.github.stanis360.traumaquarium.Hooks} die Boni einträgt. Fehlt eine Mod, passiert nichts. */
@Pseudo
@Mixin(targets = {
        "io.github.stanis360.miniplanet.block.LaserBlockEntity",
        "io.github.stanis360.miniplanet.block.AnchorBlockEntity",
        "io.github.stanis360.miniplanet.block.OrbitBlockEntity",
        "io.github.stanis360.miniplanet.block.StarBlockEntity",
        "io.github.stanis360.miniplanet.block.ShellBlockEntity",
        "io.github.stanis360.leviathan.block.DockEntity",
        "io.github.stanis360.leviathan.block.CraneEntity",
        "io.github.stanis360.leviathan.block.TowerEntity",
        "io.github.stanis360.zeitriss.block.AnchorBlockEntity",
        "io.github.stanis360.sturmzucht.block.KettleBlockEntity",
        "io.github.stanis360.klangkraftwerk.block.HeartBlockEntity",
        "io.github.stanis360.vulkanzucht.block.CoreBlockEntity",
        "io.github.stanis360.schwarzesloch.block.HoleBlockEntity",
        "io.github.stanis360.beutegolem.block.GateBlockEntity",
        "io.github.stanis360.weltenbaum.block.HeartBlockEntity",
        "io.github.stanis360.stadtimglas.block.CityBlockEntity"
}, remap = false)
abstract class MachineMixin {}
