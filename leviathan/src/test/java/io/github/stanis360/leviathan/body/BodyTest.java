package io.github.stanis360.leviathan.body;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.stanis360.leviathan.logic.Taste;
import org.junit.jupiter.api.Test;

class BodyTest {
    @Test
    void everyZoneHasOneSpeciesPerTaste() {
        for (int zone = 1; zone <= Species.ZONES; zone++) {
            for (Taste taste : Taste.values()) {
                assertEquals(zone, Species.of(zone, taste).zone);
            }
        }
        assertEquals(21, Species.values().length);
    }

    @Test
    void bodiesAreWholeAndDeterministic() {
        for (Species species : Species.values()) {
            Body body = new BodyBuilder(species).build();
            Body again = new BodyBuilder(species).build();
            assertTrue(body.nodeCount >= 25, species + " trägt zu wenig Erz: " + body.nodeCount);
            assertEquals(Body.BOXES, body.boxes.size());
            for (int i = 0; i < body.parts.size(); i++) {
                Part part = body.parts.get(i);
                assertTrue(part.parent < i, "Teile müssen nach ihrem Träger kommen");
                assertEquals(part.voxels, again.parts.get(i).voxels, species + " ist nicht immer gleich");
                assertEquals(part.nodes, again.parts.get(i).nodes);
            }
            for (Body.Box box : body.boxes) {
                assertTrue(box.x1() > box.x0() && box.y1() > box.y0() && box.z1() > box.z0(), species + " hat ein leeres Trefferfeld");
            }
            assertTrue(body.seatY > 0 && body.low <= body.bottom);
        }
    }
}
