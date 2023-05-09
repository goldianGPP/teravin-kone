package com.teravin.kone.integration.rcgif.app.service;

import com.teravin.base.BusinessException;
import com.teravin.kone.integration.rcgif.app.domain.MessageCall;
import com.teravin.kone.integration.rcgif.app.domain.TcpHost;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.Arrays;

@Slf4j
public class SocketClientService {

    private final int timeout;

    private final TcpHost tcpHost;

    private Socket socket;

    public SocketClientService(TcpHost tcpHost, int timeout) throws IOException {
        this.tcpHost = tcpHost;
        this.timeout = timeout;
    }

    public void connect() throws IOException {
        socket = new Socket(tcpHost.getIp(), tcpHost.getPort());
        socket.setSoTimeout(timeout);
    }

    public void disconnect() {
        try {
            socket.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public byte[] sendMessageWithResponse(MessageCall messageCall) {
        if (socket.isConnected()){
            try {
                sendMessage(messageCall);
                byte[] response = new byte[1024];
                int numBytes = socket.getInputStream().read(response);

                return Arrays.copyOf(response, numBytes);
            } catch (SocketTimeoutException e){
                log.info("SOCKET TIMEOUT {} seconds", timeout);
                throw new BusinessException("SKT-00002");
            } catch (IOException e) {
                log.info("SOCKET NOT ACCEPTING REQUEST");
                throw new BusinessException("SKT-00003");
            }
        } else {
            throw new BusinessException("SKT-00001", "No Socket Connection");
        }
    }

    public void sendMessage(MessageCall messageCall){
        try {
            log.info("SEND MESSAGE TO {}:{}", socket.getInetAddress().getHostAddress(), socket.getPort());
            OutputStream out = socket.getOutputStream();

            out.write(messageCall.getMessage());
            out.flush();
        } catch (SocketException e){
            throw new BusinessException("SKT-00001", "No Socket Connection");
        } catch (IOException e) {
            log.error(":::SocketClientService::: -sendMessage", e);
        }
    }
}
