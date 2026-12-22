package io.github.stanis360.sternweber.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShapeTest {
    private static Shape shape(int stars, int... pairs) {
        List<int[]> links = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            links.add(new int[] {pairs[i], pairs[i + 1]});
        }
        return Shape.of(stars, links);
    }

    @Test
    void knowsAllShapes() {
        assertEquals(Shape.TRIANGLE, shape(3, 0, 1, 1, 2, 2, 0));
        assertEquals(Shape.CHAIN, shape(3, 0, 1, 1, 2));
        assertEquals(Shape.CHAIN, shape(5, 3, 1, 1, 0, 0, 4, 4, 2));
        assertEquals(Shape.RING, shape(4, 0, 1, 1, 2, 2, 3, 3, 0));
        assertEquals(Shape.CROWN, shape(4, 0, 1, 0, 2, 0, 3));
        assertEquals(Shape.CROWN, shape(6, 5, 1, 5, 2, 5, 3, 5, 0, 5, 4));
        assertEquals(Shape.KITE, shape(4, 0, 1, 1, 2, 2, 0, 2, 3));
        assertEquals(Shape.KITE, shape(6, 0, 1, 1, 2, 2, 3, 3, 0, 3, 4, 4, 5));
        assertEquals(Shape.HOURGLASS, shape(5, 0, 1, 1, 2, 2, 0, 2, 3, 3, 4, 4, 2));
    }

    @Test
    void ignoresUnknownShapes() {
        assertNull(shape(2, 0, 1));
        assertNull(shape(4, 0, 1, 1, 2, 2, 3, 3, 0, 0, 2), "Viereck mit Diagonale");
        assertNull(shape(5, 0, 1, 0, 2, 0, 3, 3, 4), "Krone mit langem Strahl");
        assertNull(shape(6, 0, 1, 1, 2, 2, 0, 3, 4, 4, 5, 5, 3, 0, 3), "Zwei Dreiecke an einer Linie");
        assertNull(shape(5, 0, 1, 1, 2, 2, 0, 2, 3, 2, 4), "Dreieck mit zwei Schweifen");
    }
}
