package dev.crossforge.api.event;

@FunctionalInterface
public interface ItemUseHandler {
    UseResult use(ItemUseContext ctx);
}
