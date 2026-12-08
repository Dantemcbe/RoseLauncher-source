package org.cloudburstmc.protocol.common.util;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import io.netty.buffer.CompositeByteBuf;
import io.netty.util.concurrent.FastThreadLocal;

import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

public class Zlib {
    public static final Zlib DEFAULT = new Zlib(false);
    public static final Zlib RAW = new Zlib(true);

    private static final int CHUNK = 8192;

    private final FastThreadLocal<Inflater> inflaterLocal;
    private final FastThreadLocal<java.util.HashMap<Integer, Deflater>> deflaterLocal;
    private final FastThreadLocal<byte[]> chunkBytes;
    private final boolean raw;

    private Zlib(boolean raw) {
        this.raw = raw;
        this.inflaterLocal = new FastThreadLocal<Inflater>() {
            @Override
            protected Inflater initialValue() {
                return new Inflater(raw);
            }
        };



        this.deflaterLocal = new FastThreadLocal<java.util.HashMap<Integer, Deflater>>() {
            @Override
            protected java.util.HashMap<Integer, Deflater> initialValue() {
                return new java.util.HashMap<>();
            }
        };
        this.chunkBytes = new FastThreadLocal<byte[]>() {
            @Override
            protected byte[] initialValue() {
                return new byte[CHUNK];
            }
        };
    }

    public ByteBuf inflate(ByteBuf buffer, int maxSize) throws DataFormatException {
        ByteBuf source = null;
        ByteBuf decompressed = ByteBufAllocator.DEFAULT.ioBuffer();
        boolean success = false;

        try {
            if (!buffer.isDirect() || (buffer instanceof CompositeByteBuf && ((CompositeByteBuf) buffer).numComponents() > 1)) {
                ByteBuf temporary = ByteBufAllocator.DEFAULT.ioBuffer();
                temporary.writeBytes(buffer);
                source = temporary;
            } else {
                source = buffer;
            }

            Inflater inflater = inflaterLocal.get();
            inflater.reset();

            byte[] input = new byte[source.readableBytes()];
            source.getBytes(source.readerIndex(), input);
            inflater.setInput(input);

            byte[] chunk = chunkBytes.get();
            while (!inflater.finished()) {
                int read = inflater.inflate(chunk);
                if (read <= 0) {
                    break;
                }
                decompressed.writeBytes(chunk, 0, read);
                if (maxSize > 0 && decompressed.writerIndex() >= maxSize) {
                    throw new DataFormatException("Inflated data exceeds maximum size");
                }
            }
            success = true;
            return decompressed;
        } finally {
            if (!success) {
                decompressed.release();
            }
            if (source != null && source != buffer) {
                source.release();
            }
        }
    }

    public void deflate(ByteBuf uncompressed, ByteBuf compressed, int level) throws DataFormatException {
        java.util.HashMap<Integer, Deflater> byLevel = deflaterLocal.get();
        Deflater deflater = byLevel.get(level);
        if (deflater == null) {
            deflater = new Deflater(level, raw);
            byLevel.put(level, deflater);
        }
        deflater.reset();

        byte[] input = new byte[uncompressed.readableBytes()];
        uncompressed.getBytes(uncompressed.readerIndex(), input);
        deflater.setInput(input);
        deflater.finish();

        byte[] chunk = chunkBytes.get();
        while (!deflater.finished()) {
            int read = deflater.deflate(chunk);
            if (read <= 0) {
                break;
            }
            compressed.writeBytes(chunk, 0, read);
        }
    }
}
