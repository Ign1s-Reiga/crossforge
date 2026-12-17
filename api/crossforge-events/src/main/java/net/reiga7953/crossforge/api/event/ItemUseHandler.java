package net.reiga7953.crossforge.api.event;

@FunctionalInterface
public interface ItemUseHandler {
    UseResult use(ItemUseContext ctx);
}
