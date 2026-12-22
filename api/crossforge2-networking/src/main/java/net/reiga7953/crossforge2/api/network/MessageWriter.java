package net.reiga7953.crossforge2.api.network;

/** メッセージの内容の書き出し先。 */
public interface MessageWriter {
    void writeBoolean(boolean value);

    void writeInt(int value);

    void writeLong(long value);

    void writeFloat(float value);

    void writeDouble(double value);

    void writeString(String value);

    void writeBytes(byte[] value);
}
