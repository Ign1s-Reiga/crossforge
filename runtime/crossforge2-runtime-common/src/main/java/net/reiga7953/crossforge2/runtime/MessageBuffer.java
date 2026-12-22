package net.reiga7953.crossforge2.runtime;

import net.reiga7953.crossforge2.api.network.MessageReader;
import net.reiga7953.crossforge2.api.network.MessageWriter;

import java.io.ByteArrayOutputStream;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/** メッセージの内容とバイト列の変換。数値はビッグエンディアン、文字列とバイト列は先頭に長さを付ける。 */
final class MessageBuffer {
    private MessageBuffer() {
    }

    static final class Writer implements MessageWriter {
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        byte[] toBytes() {
            return bytes.toByteArray();
        }

        void append(Writer other) {
            write(other.toBytes());
        }

        private void write(byte[] value) {
            bytes.write(value, 0, value.length);
        }

        @Override
        public void writeBoolean(boolean value) {
            bytes.write(value ? 1 : 0);
        }

        @Override
        public void writeInt(int value) {
            write(ByteBuffer.allocate(Integer.BYTES).putInt(value).array());
        }

        @Override
        public void writeLong(long value) {
            write(ByteBuffer.allocate(Long.BYTES).putLong(value).array());
        }

        @Override
        public void writeFloat(float value) {
            writeInt(Float.floatToRawIntBits(value));
        }

        @Override
        public void writeDouble(double value) {
            writeLong(Double.doubleToRawLongBits(value));
        }

        @Override
        public void writeString(String value) {
            writeBytes(value.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public void writeBytes(byte[] value) {
            writeInt(value.length);
            write(value);
        }
    }

    static final class Reader implements MessageReader {
        private final ByteBuffer bytes;

        Reader(byte[] data) {
            this.bytes = ByteBuffer.wrap(data);
        }

        boolean isFinished() {
            return !bytes.hasRemaining();
        }

        @Override
        public boolean readBoolean() {
            return bytes.get() != 0;
        }

        @Override
        public int readInt() {
            return bytes.getInt();
        }

        @Override
        public long readLong() {
            return bytes.getLong();
        }

        @Override
        public float readFloat() {
            return Float.intBitsToFloat(readInt());
        }

        @Override
        public double readDouble() {
            return Double.longBitsToDouble(readLong());
        }

        @Override
        public String readString() {
            return new String(readBytes(), StandardCharsets.UTF_8);
        }

        /** 長さは相手が自由に書けるので、確保する前に残りの量と比べる。 */
        @Override
        public byte[] readBytes() {
            int length = readInt();
            if (length < 0 || length > bytes.remaining()) {
                throw new BufferUnderflowException();
            }
            byte[] value = new byte[length];
            bytes.get(value);
            return value;
        }
    }
}
