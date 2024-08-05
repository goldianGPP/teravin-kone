package com.teravin.kone.integration.rcgif.app.domain;

import com.teravin.kone.integration.rcgif.app.EndianSize;
import com.teravin.kone.integration.rcgif.app.MessageType;
import com.teravin.kone.integration.rcgif.app.dto.HeaderDto;
import com.teravin.kone.integration.rcgif.app.dto.SubHeaderDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.DecoderException;
import org.apache.commons.codec.binary.Hex;

import java.nio.ByteBuffer;
import java.time.Instant;

@Slf4j
public class MessageCall {

    private static final long EPOCH_DIFFERENCE = 116444736000000000L;

    private ByteBuffer byteBuffer;

    public static MessageCallBuilder builder(HeaderDto headerDto, SubHeaderDto subHeaderDto) throws DecoderException {
        ByteBuffer byteBuffer = ByteBuffer.allocate(Integer.parseInt(headerDto.getLength(), 16));
        byteBuffer.put(Hex.decodeHex(headerDto.toString() + subHeaderDto.toString()));
        byteBuffer.put(getTimeStamp());

        return new MessageCallBuilder(byteBuffer);
    }

    public static MessageCallBuilder builder(HeaderDto headerDto) throws DecoderException {
        ByteBuffer byteBuffer = ByteBuffer.allocate(Integer.parseInt(headerDto.getLength(), 16));
        byteBuffer.put(Hex.decodeHex(headerDto.toString()));
        byteBuffer.put(getTimeStamp());

        return new MessageCallBuilder(byteBuffer);
    }

    private static byte[] getTimeStamp() {
        Instant now = Instant.now();
        long timestamp = now.toEpochMilli() * 10000L + EPOCH_DIFFERENCE;
        ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES);
        buffer.putLong(timestamp);
        return buffer.array();
    }

    public byte[] getMessage() {
        return byteBuffer.array();
    }

    public static class MessageCallBuilder {

        private final ByteBuffer byteBuffer;

        public MessageCallBuilder(ByteBuffer byteBuffer) {
            this.byteBuffer = byteBuffer;
        }

        public MessageCallBuilder nextValue(byte byteValue) {
            byteBuffer.put(byteValue);
            return this;
        }

        public MessageCallBuilder nextValue(short shortValue) {
            byteBuffer.putShort(shortValue);
            return this;
        }

        public MessageCallBuilder nextValue(int intValue) {
            byteBuffer.putInt(intValue);
            return this;
        }

        public MessageCallBuilder nextValue(long longValue) {
            byteBuffer.putLong(longValue);
            return this;
        }

        public MessageCallBuilder nextValue(String hexValue) {
            try {
                byteBuffer.put(Hex.decodeHex(hexValue));
                return this;
            } catch (DecoderException e) {
                throw new RuntimeException(e);
            }
        }

        public MessageCall build() {
            MessageCall messageCall = new MessageCall();
            messageCall.byteBuffer = byteBuffer;
            return messageCall;
        }
    }

}
