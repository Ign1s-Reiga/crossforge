package net.reiga7953.crossforge2.api.network;

/**
 * 受け取ったメッセージの内容。書いた順に読む。
 * 内容が足りないと例外になり、そのメッセージは捨てられる。この例外は捕まえなくてよい。
 */
public interface MessageReader {
    boolean readBoolean();

    int readInt();

    long readLong();

    float readFloat();

    double readDouble();

    String readString();

    byte[] readBytes();
}
