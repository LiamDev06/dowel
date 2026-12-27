package dev.liamnet.dowel.generator.genericfixture;

public class Envelope<T> {

    private final T content;

    public Envelope(final T content) {
        this.content = content;
    }

    public T getContent() {
        return content;
    }
}
