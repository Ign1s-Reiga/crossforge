package net.reiga7953.crossforge2.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * この API を使うために必要な Capability（設計書 13 章）。
 * ビルド時の検査器が API の JAR から読み取り、共通コードの呼び出しと照合する。
 */
@Retention(RetentionPolicy.CLASS)
@java.lang.annotation.Target({ElementType.METHOD, ElementType.FIELD})
public @interface Requires {
    String value();
}
