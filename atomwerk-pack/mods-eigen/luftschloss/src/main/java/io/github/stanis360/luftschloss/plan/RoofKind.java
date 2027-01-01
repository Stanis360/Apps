package io.github.stanis360.luftschloss.plan;

public enum RoofKind {
    /** Der Stil oder die Bauform entscheidet. */
    AUTO, GABLE, HIP, STEEP, FLAT, BATTLEMENT, SHED, BARREL, GLASS;

    /** Sägezahn, Tonne und Glas gibt es nur auf einfachen rechteckigen Hallen. */
    public boolean fits(BuildKind kind) {
        if (this == AUTO) {
            return true;
        }
        return kind.roofChoice && (ordinal() <= BATTLEMENT.ordinal() || kind == BuildKind.FACTORY || kind == BuildKind.WAREHOUSE || kind == BuildKind.HALL);
    }

    public RoofKind next(BuildKind kind) {
        RoofKind next = this;
        do {
            next = values()[(next.ordinal() + 1) % values().length];
        } while (!next.fits(kind));
        return next;
    }
}
