package io.github.stanis360.himmelszentrale.read;

import io.github.stanis360.himmelszentrale.hub.Gauge;
import io.github.stanis360.himmelszentrale.hub.Gauge.Unit;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Report;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.himmelszentrale.hub.Extra;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import sonar.fluxnetworks.common.connection.FluxNetwork;
import sonar.fluxnetworks.common.connection.FluxNetworkData;
import sonar.fluxnetworks.common.connection.NetworkStatistics;

/** Zeigt bei jedem Flux-Netz, was hineingeht, was herauskommt und wie lange der Speicher noch reicht. */
final class FluxReader implements Readers.ModReader {
    @Override
    public void register(Readers readers) {
        Item icon = BuiltInRegistries.ITEM.get(ResourceLocation.parse("fluxnetworks:flux_controller"));
        readers.extra(() -> {
            List<Extra> all = new ArrayList<>();
            for (FluxNetwork network : FluxNetworkData.getAllNetworks()) {
                NetworkStatistics stats = network.getStatistics();
                if (stats.getConnectionCount() > 0) {
                    all.add(new Extra("fluxnetworks:" + network.getNetworkID(), Group.POWER, icon, Component.literal(network.getNetworkName()), read(stats)));
                }
            }
            return all;
        });
    }

    private static Report read(NetworkStatistics stats) {
        Report report = stats.fluxPlugCount == 0 ? Report.say(State.ALARM, "flux_no_plug")
                : stats.fluxPointCount == 0 ? Report.say(State.IDLE, "flux_no_point") : Report.say(State.GOOD, "flux_running");
        return report.number("flux_in", stats.energyInput, Unit.ENERGY_RATE).number("flux_out", stats.energyOutput, Unit.ENERGY_RATE)
                .supply("flux_stored", stats.totalEnergy, 0, Gauge.ENERGY, Unit.ENERGY);
    }
}
