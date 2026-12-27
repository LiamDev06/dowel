package dev.liamnet.dowel.generator.genericfixture;

public class PageEnvelope<E> extends Envelope<PageOf<E>> {

    public PageEnvelope(final PageOf<E> content) {
        super(content);
    }
}
