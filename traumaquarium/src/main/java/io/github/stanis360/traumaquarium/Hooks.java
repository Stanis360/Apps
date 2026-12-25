package io.github.stanis360.traumaquarium;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Trägt die Boni in die Anlagen der anderen eigenen Mods ein.
 *
 * <p>Alle diese Mods multiplizieren Ausbeute und Verbrauch schon mit einer Einstellung aus ihrer Konfiguration. Direkt hinter dem
 * Lesen dieser Einstellung kommt hier der Bonus des Riffs dazu. So bleiben ihre eigenen Regeln unberührt.
 */
public final class Hooks {
    private static final Logger LOG = LoggerFactory.getLogger("Traumaquarium");
    private static final String REEFS = "io/github/stanis360/traumaquarium/Reefs";
    private static final String SPECIES = "io/github/stanis360/traumaquarium/logic/Species";
    private static final String LESS = "SPARSEEPFERD";

    /** Klasse, Methode, Einstellung, Art. Das Sparseepferd senkt den Wert, alle anderen erhöhen ihn. */
    private record Hook(String type, String method, String setting, String species) {}

    private static final List<Hook> HOOKS = """
            miniplanet.block.LaserBlockEntity serverTick LASER_SPEED ERZWELS
            miniplanet.block.AnchorBlockEntity grow GROWTH_SPEED ERZWELS
            miniplanet.block.AnchorBlockEntity energyCost ENERGY_COST SPARSEEPFERD
            miniplanet.block.OrbitBlockEntity rolls MOON_SPEED ERZWELS
            miniplanet.block.StarBlockEntity produce STAR_SPEED ERZWELS
            miniplanet.block.ShellBlockEntity update SHELL_POWER ZITTERROCHEN
            leviathan.block.DockEntity live YIELD ERZWELS
            leviathan.block.DockEntity live FOOD SPARSEEPFERD
            leviathan.block.DockEntity foodPerMinute FOOD SPARSEEPFERD
            leviathan.block.CraneEntity haul YIELD ERZWELS
            leviathan.block.CraneEntity spear YIELD ERZWELS
            leviathan.block.CraneEntity move ENERGY SPARSEEPFERD
            leviathan.block.CraneEntity hooked ENERGY SPARSEEPFERD
            leviathan.block.TowerEntity tick ENERGY SPARSEEPFERD
            zeitriss.block.AnchorBlockEntity run YIELD ERZWELS
            zeitriss.block.AnchorBlockEntity loops LOOP_YIELD ERZWELS
            zeitriss.block.AnchorBlockEntity loops ENERGY SPARSEEPFERD
            zeitriss.block.AnchorBlockEntity usePower ENERGY SPARSEEPFERD
            sturmzucht.block.KettleBlockEntity strike ENERGY ZITTERROCHEN
            sturmzucht.block.KettleBlockEntity grow UPKEEP SPARSEEPFERD
            sturmzucht.block.KettleBlockEntity availableEnergy UPKEEP SPARSEEPFERD
            sturmzucht.block.KettleBlockEntity useDust UPKEEP SPARSEEPFERD
            klangkraftwerk.block.HeartBlockEntity output ENERGY ZITTERROCHEN
            vulkanzucht.block.CoreBlockEntity runTurbines ENERGY ZITTERROCHEN
            vulkanzucht.block.CoreBlockEntity erupt ENERGY ZITTERROCHEN
            vulkanzucht.block.CoreBlockEntity hunger HUNGER SPARSEEPFERD
            vulkanzucht.block.CoreBlockEntity selfFeedingCost HUNGER SPARSEEPFERD
            schwarzesloch.block.HoleBlockEntity tearApart LOOT SCHATTENAAL
            schwarzesloch.block.HoleBlockEntity orbit ENERGY SPARSEEPFERD
            schwarzesloch.block.HoleBlockEntity orbit APPETITE SPARSEEPFERD
            beutegolem.block.GateBlockEntity win LOOT SCHATTENAAL
            weltenbaum.block.HeartBlockEntity harvest FRUIT_YIELD FRUCHTSEGLER
            weltenbaum.block.HeartBlockEntity ripen UPKEEP SPARSEEPFERD
            weltenbaum.block.HeartBlockEntity visit UPKEEP SPARSEEPFERD
            stadtimglas.block.CityBlockEntity work WORK_SPEED UHRWERKSKRABBE
            stadtimglas.block.CityBlockEntity eat HUNGER SPARSEEPFERD
            stadtimglas.block.CityBlockEntity usePower ENERGY_USE SPARSEEPFERD
            """.lines().map(line -> line.split(" ")).map(p -> new Hook("io.github.stanis360." + p[0], p[1], p[2], p[3])).toList();

    private static final List<String> BROKEN = new CopyOnWriteArrayList<>();

    private Hooks() {}

    /** Stellen, an denen ein Bonus fehlt, weil eine Mod inzwischen anders aussieht. Zählt nur schon geladene Klassen. */
    public static List<String> broken() {
        return BROKEN;
    }

    public static void applyAll(String targetName, ClassNode target) {
        for (Hook hook : HOOKS) {
            if (hook.type.equals(targetName) && !apply(hook, target)) {
                // Kein Absturz: Die Anlage läuft normal weiter, nur ohne diesen Bonus.
                BROKEN.add(targetName + "." + hook.method + " " + hook.setting);
                LOG.error("Bonus {} passt nicht zu dieser Version von {}: {} in {} fehlt", hook.species, targetName, hook.setting, hook.method);
            }
        }
    }

    private static boolean apply(Hook hook, ClassNode target) {
        boolean found = false;
        for (MethodNode method : target.methods) {
            if (!method.name.equals(hook.method) || (method.access & Opcodes.ACC_STATIC) != 0) {
                continue;
            }
            for (AbstractInsnNode node : method.instructions.toArray()) {
                if (node instanceof FieldInsnNode field && field.getOpcode() == Opcodes.GETSTATIC && field.name.equals(hook.setting)
                        && instructionAfter(field) instanceof MethodInsnNode get && get.name.equals("get") && get.desc.equals("()Ljava/lang/Object;")) {
                    InsnList added = new InsnList();
                    added.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    added.add(new InsnNode(Opcodes.SWAP));
                    if (hook.species.equals(LESS)) {
                        added.add(new MethodInsnNode(Opcodes.INVOKESTATIC, REEFS, "less", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"));
                    } else {
                        added.add(new FieldInsnNode(Opcodes.GETSTATIC, SPECIES, hook.species, "L" + SPECIES + ";"));
                        added.add(new MethodInsnNode(Opcodes.INVOKESTATIC, REEFS, "more", "(Ljava/lang/Object;Ljava/lang/Object;L" + SPECIES + ";)Ljava/lang/Object;"));
                    }
                    method.instructions.insert(get, added);
                    method.maxStack += 2;
                    found = true;
                }
            }
        }
        return found;
    }

    /** Zeilennummern und Sprungmarken stehen auch in der Liste, sind aber keine Befehle. */
    private static AbstractInsnNode instructionAfter(AbstractInsnNode node) {
        do {
            node = node.getNext();
        } while (node != null && node.getOpcode() < 0);
        return node;
    }
}
