package com.teravin.kone.integration.rcgif.app.converter;

import com.teravin.kone.integration.rcgif.app.dto.HeaderDto;
import com.teravin.kone.integration.rcgif.app.dto.SubHeaderDto;
import com.teravin.kone.integration.rcgif.app.dto.TransportationCallDto;
import org.apache.commons.codec.binary.Hex;

import java.nio.ByteBuffer;
import java.util.Arrays;

public class ByteConverter {

    public static HeaderDto toHeaderDto(byte[] message) {
        ByteBuffer buffer = ByteBuffer.wrap(message);
        HeaderDto headerDto = new HeaderDto();

        headerDto.setEndian(String.format("%02x", buffer.get()));
        headerDto.setLength(String.format("%08x", buffer.getInt()));
        headerDto.setAppDestinationCall(String.format("%04x", buffer.getShort()));
        headerDto.setDestinationCall(String.format("%04x", buffer.getShort()));

        return headerDto;
    }

    public static SubHeaderDto toHeartBeatDto(byte[] message) {
        ByteBuffer buffer = ByteBuffer.wrap(message);
        SubHeaderDto subHeaderDto = new SubHeaderDto();

        subHeaderDto.setEndian(String.format("%02x", buffer.get()));
        subHeaderDto.setLength(String.format("%08x", buffer.getInt()));
        subHeaderDto.setAppDestinationCall(String.format("%04x", buffer.getShort()));
        subHeaderDto.setDestinationCall(String.format("%04x", buffer.getShort()));
        subHeaderDto.setTimeStamp(String.format("%016x", buffer.getLong()));

        return subHeaderDto;
    }

    public static TransportationCallDto toTransportationCallDto(byte[] message) {
        ByteBuffer buffer = ByteBuffer.wrap(message);
        TransportationCallDto transportationCallDto = new TransportationCallDto();

        //header
        transportationCallDto.setEndian(String.format("%02x", buffer.get()));
        transportationCallDto.setLength(String.format("%08x", buffer.getInt()));
        transportationCallDto.setAppDestinationCall(String.format("%04x", buffer.getShort()));
        transportationCallDto.setDestinationCall(String.format("%04x", buffer.getShort()));
        //sub header
        transportationCallDto.setApplicationMessageType(String.format("%04x", buffer.getShort()));
        transportationCallDto.setMajorVersion(String.format("%02x", buffer.get()));
        transportationCallDto.setMinorVersion(String.format("%02x", buffer.get()));
        transportationCallDto.setMessageId(String.format("%08x", buffer.getInt()));
        transportationCallDto.setResponseId(String.format("%08x", buffer.getInt()));
        transportationCallDto.setTimeStamp(Long.toHexString(buffer.getLong()));
        //data
        transportationCallDto.setTerminalId(buffer.getShort());
        transportationCallDto.setDestinationCallType(buffer.getShort());
        transportationCallDto.setResponseCode(buffer.get());

        transportationCallDto.setPassengerId(Hex.encodeHexString(Arrays.copyOfRange(message, buffer.position(), buffer.position() + 16)));
        buffer.position(buffer.position() + 16);

        transportationCallDto.setServingElevatorId(buffer.get());
        transportationCallDto.setServingDeck(buffer.get());
        transportationCallDto.setSourceFloor(buffer.get());
        transportationCallDto.setSourceSide(buffer.get());
        transportationCallDto.setDepartureLobby(buffer.get());
        transportationCallDto.setDestinationFloor(buffer.get());
        transportationCallDto.setDestinationSide(buffer.get());
        transportationCallDto.setEstimateTimeArrival(buffer.getShort());
        transportationCallDto.setTransferFloor(buffer.get());
        transportationCallDto.setTransferSide(buffer.get());
        transportationCallDto.setTransferLobby(buffer.get());

        return transportationCallDto;
    }
}
