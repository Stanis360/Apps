package io.github.stanis360.wolkenweide.animal;

/** Was auf der Wolke stehen kann. Jedes Stück gibt es höchstens einmal. */
public enum Decor {
    POND, FLOWERS, SALT, TREE, NEST, LANTERN, BELL;

    public final String id = name().toLowerCase(java.util.Locale.ROOT);

    public int bit() {
        return 1 << ordinal();
    }
}
