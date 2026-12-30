package betterdiscord.fabric;

import betterdiscord.BetterDiscord;
import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.nio.charset.StandardCharsets;

/**
 * The plugin channel, taken from the connection before the game reads its packets: how a mod names a channel to the game changes with
 * almost every version, the packets themselves do not.
 */
final class Wire extends ChannelInboundHandlerAdapter {
    private static final byte[] NAME = BetterDiscord.CHANNEL.getBytes(StandardCharsets.UTF_8);
    private static final String HANDLER = "betterdiscord";

    /** False if this is no connection to a server. */
    static boolean attach(final Channel channel) {
        if (channel.pipeline().get("decoder") == null || channel.pipeline().get("encoder") == null) return false;
        if (channel.pipeline().get(HANDLER) == null) channel.pipeline().addBefore("decoder", HANDLER, new Wire());
        return true;
    }

    /** The packet's number, then the name of the channel. */
    @Override public void channelRead(ChannelHandlerContext context, Object message) throws Exception {
        if (message instanceof ByteBuf) {
            ByteBuf b = (ByteBuf) message;
            int at = b.readerIndex(), end = b.writerIndex(), n = 0;
            while (at < end && n < 5 && b.getByte(at) < 0) { at++; n++; }
            at++;
            if (end - at > NAME.length && b.getByte(at) == NAME.length && same(b, at + 1)) {
                byte[] data = new byte[end - at - 1 - NAME.length];
                b.getBytes(at + 1 + NAME.length, data);
                b.release();
                BetterDiscord.received.add(data);
                return;
            }
        }
        context.fireChannelRead(message);
    }
    private static boolean same(ByteBuf b, int at) { for (int i = 0; i < NAME.length; i++) if (b.getByte(at + i) != NAME[i]) return false; return true; }

    static void send(final Channel channel, final int packet, final byte[] data) {
        channel.eventLoop().execute(new Runnable() {
            @Override public void run() {
                ChannelHandlerContext encoder = channel.pipeline().context("encoder");
                if (encoder == null) return;
                ByteBuf b = channel.alloc().buffer();
                b.writeByte(packet).writeByte(NAME.length).writeBytes(NAME).writeBytes(data);
                // From here on: compressed, encrypted and sent like any packet the game wrote.
                encoder.writeAndFlush(b);
            }
        });
    }

    /** The number of the client's plugin message; the game's own table of packets has no name for it that stays. */
    static int packet(String version) {
        String[] v = version.split("[.\\-+ ]");
        int major = number(v, 1), minor = number(v, 2);
        if (number(v, 0) == 26) return major <= 3 ? 0x16 : -1;
        if (number(v, 0) != 1) return -1;
        switch (major) {
            case 14: case 15: case 16: return 0x0B;
            case 17: case 18: return 0x0A;
            case 19: return minor == 0 ? 0x0C : minor < 3 ? 0x0D : minor == 3 ? 0x0C : 0x0D;
            case 20: return minor < 2 ? 0x0D : minor == 2 ? 0x0F : minor < 5 ? 0x10 : 0x12;
            case 21: return minor < 2 ? 0x12 : minor < 6 ? 0x14 : 0x15;
            default: return -1;
        }
    }
    private static int number(String[] v, int i) { try { return i < v.length ? Integer.parseInt(v[i]) : 0; } catch (NumberFormatException e) { return 0; } }
}
