package betterdiscord;

import java.io.DataInputStream;
import java.io.IOException;

/** A Discord message as the server describes it. */
final class Message {
    static final int IMAGE = 1, VIDEO = 2, STICKER = 3, AUDIO = 4, FILE = 5;
    static final class Attachment { int kind, width, height; long media, size; String name, url; }

    long id;
    String author, replyAuthor, replyText, body;
    String[] emojiNames, links;
    long[] emoji;
    Attachment[] files;

    static Message read(DataInputStream in) throws IOException {
        Message m = new Message();
        m.id = in.readLong();
        m.author = in.readUTF();
        if (in.readByte() != 0) { m.replyAuthor = in.readUTF(); m.replyText = in.readUTF(); }
        m.body = in.readUTF();
        m.emoji = new long[in.readUnsignedByte()];
        m.emojiNames = new String[m.emoji.length];
        for (int i = 0; i < m.emoji.length; i++) { m.emojiNames[i] = in.readUTF(); m.emoji[i] = in.readLong(); }
        m.links = new String[in.readUnsignedByte()];
        for (int i = 0; i < m.links.length; i++) m.links[i] = in.readUTF();
        m.files = new Attachment[in.readUnsignedByte()];
        for (int i = 0; i < m.files.length; i++) {
            Attachment a = m.files[i] = new Attachment();
            a.kind = in.readUnsignedByte();
            a.name = in.readUTF();
            a.url = in.readUTF();
            a.media = in.readLong();
            a.width = in.readUnsignedShort();
            a.height = in.readUnsignedShort();
            a.size = in.readInt() & 0xffffffffL;
        }
        return m;
    }
}
