package net.reiga7953.crossforge.runtime;

import net.reiga7953.crossforge.api.Id;
import net.reiga7953.crossforge.api.Side;
import net.reiga7953.crossforge.api.network.MessageCodec;
import net.reiga7953.crossforge.api.network.MessageContext;
import net.reiga7953.crossforge.api.network.MessageHandler;
import net.reiga7953.crossforge.api.network.MessageToClient;
import net.reiga7953.crossforge.api.network.MessageToServer;
import net.reiga7953.crossforge.api.world.CrossPlayer;
import net.reiga7953.crossforge.api.world.CrossWorld;
import net.reiga7953.crossforge.spi.CrossForgeBackend;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** 登録したメッセージの表。送るときに ID を先頭に付け、受け取ったら ID で振り分ける。 */
final class MessageTable {
    /** 1.12.2 と現代版は、どちらもクライアントから 32767 バイトまでしか送れない。ID と FML の情報の分を引いておく。 */
    private static final int MAX_BYTES = 30000;

    private final CrossForgeBackend backend;
    private final RuntimeWarnings warnings;
    private final Supplier<EventScope> scopes;
    private final Map<Id, Message<?>> toServer = new HashMap<>();
    private final Map<Id, Message<?>> toClient = new HashMap<>();

    MessageTable(CrossForgeBackend backend, RuntimeWarnings warnings, Supplier<EventScope> scopes) {
        this.backend = backend;
        this.warnings = warnings;
        this.scopes = scopes;
    }

    <T> MessageToServer<T> toServer(Id id, MessageCodec<T> codec, MessageHandler<T> handler) {
        Message<T> message = new Message<>(id, codec, handler);
        toServer.put(id, message);
        return message.new ToServer();
    }

    <T> MessageToClient<T> toClient(Id id, MessageCodec<T> codec, MessageHandler<T> handler) {
        Message<T> message = new Message<>(id, codec, handler);
        toClient.put(id, message);
        return message.new ToClient();
    }

    /** 内容は相手が自由に作れる。警告には内容を載せず、同じプレイヤーについて何度も出さない。 */
    void receiveFromClient(byte[] data, CrossPlayer player, CrossWorld world) {
        receive(toServer, data, player, world, "プレイヤー " + player.name());
    }

    void receiveFromServer(byte[] data, CrossPlayer player, CrossWorld world) {
        receive(toClient, data, player, world, "サーバー");
    }

    private void receive(Map<Id, Message<?>> messages, byte[] data, CrossPlayer player, CrossWorld world, String sender) {
        Runnable handling;
        try {
            MessageBuffer.Reader in = new MessageBuffer.Reader(data);
            Message<?> message = messages.get(Id.parse(in.readString()));
            handling = message == null ? null : message.read(in, player, world);
        } catch (RuntimeException e) {
            // MOD の codec も、壊れた内容を渡せばどんな例外でも投げうる
            handling = null;
        }
        if (handling == null) {
            warnings.warn("CF2301", sender + " から、読めないメッセージを受け取ったので捨てました", "サーバーとクライアントに、同じ版の MOD を入れます");
            return;
        }
        handling.run();
    }

    private final class Message<T> {
        private final Id id;
        private final MessageCodec<T> codec;
        private final MessageHandler<T> handler;

        Message(Id id, MessageCodec<T> codec, MessageHandler<T> handler) {
            this.id = id;
            this.codec = codec;
            this.handler = handler;
        }

        /** 読み終えてから処理に移れるように、処理を返す。読み残しがあれば null。 */
        private Runnable read(MessageBuffer.Reader in, CrossPlayer player, CrossWorld world) {
            T message = codec.read(in);
            return !in.isFinished() ? null : () -> {
                try (EventScope scope = scopes.get()) {
                    handler.handle(message, new Context(scope.bind(CrossPlayer.class, player), scope.bind(CrossWorld.class, world)));
                }
            };
        }

        private byte[] write(T message) {
            MessageBuffer.Writer out = new MessageBuffer.Writer();
            codec.write(message, out);
            int size = out.toBytes().length;
            if (size > MAX_BYTES) {
                throw new IllegalArgumentException(id + " の内容が大きすぎます（" + size + " バイト）。送れるのは " + MAX_BYTES + " バイトまでです");
            }
            MessageBuffer.Writer data = new MessageBuffer.Writer();
            data.writeString(id.toString());
            data.append(out);
            return data.toBytes();
        }

        private CrossForgeException wrongSide(String help) {
            return new CrossForgeException("CF2302", id + " を、送れない側で送ろうとしました", help);
        }

        private final class ToServer implements MessageToServer<T> {
            @Override
            public Id id() {
                return id;
            }

            @Override
            public void send(T message) {
                // dedicated server には、クライアントの通信路のクラスが無い
                if (backend.physicalSide() != Side.CLIENT || !backend.network().sendToServer(write(message))) {
                    throw wrongSide("サーバーに送るメッセージは、クライアントのメインスレッドで送ります（isClientWorld() が true のとき）");
                }
            }
        }

        private final class ToClient implements MessageToClient<T> {
            private static final String HELP = "クライアントに送るメッセージは、サーバーのメインスレッドで送ります（isClientWorld() が false のとき）";

            @Override
            public Id id() {
                return id;
            }

            @Override
            public void send(CrossPlayer player, T message) {
                if (!backend.network().sendToPlayer((CrossPlayer) EventScope.unwrap(player), write(message))) {
                    throw wrongSide(HELP);
                }
            }

            @Override
            public void sendToAll(T message) {
                if (!backend.network().sendToAll(write(message))) {
                    throw wrongSide(HELP);
                }
            }
        }
    }

    private static final class Context implements MessageContext {
        private final CrossPlayer player;
        private final CrossWorld world;

        Context(CrossPlayer player, CrossWorld world) {
            this.player = player;
            this.world = world;
        }

        @Override
        public CrossPlayer player() {
            return player;
        }

        @Override
        public CrossWorld world() {
            return world;
        }
    }
}
