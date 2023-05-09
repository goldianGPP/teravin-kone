package com.teravin.kone.integration.rcgif.app.utils;

import com.teravin.kone.integration.rcgif.app.dto.TransportationCallDto;
import org.apache.commons.codec.binary.Hex;

import java.nio.ByteBuffer;
import java.util.Arrays;

public class MessageCallUtils {

    public static TransportationCallDto toTransportationCallDto(byte[] message){
        ByteBuffer buffer = ByteBuffer.wrap(message);
        TransportationCallDto transportationCallDto = new TransportationCallDto();

        //header
        transportationCallDto.setEndian(String.format("%02x", buffer.get()));
        transportationCallDto.setLength(Integer.toHexString(buffer.getInt()));
        transportationCallDto.setAppDestinationCall(String.format("%04x", buffer.getShort()));
        transportationCallDto.setDestinationCall(String.format("%04x", buffer.getShort()));
        //sub header
        transportationCallDto.setApplicationMessageType(String.format("%04x", buffer.getShort()));
        transportationCallDto.setMajorVersion(String.format("%02x", buffer.get()));
        transportationCallDto.setMinorVersion(String.format("%02x", buffer.get()));
        transportationCallDto.setMessageId(Integer.toHexString(buffer.getInt()));
        transportationCallDto.setResponseId(Integer.toHexString(buffer.getInt()));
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
