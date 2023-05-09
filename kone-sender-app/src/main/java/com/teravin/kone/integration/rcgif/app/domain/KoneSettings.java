package com.teravin.kone.integration.rcgif.app.domain;

import com.teravin.kone.integration.rcgif.app.EndianSize;
import lombok.Data;

@Data
public class KoneSettings {

    private EndianSize endian;
    private int timeout;
    private int heartbeat;
    private int startReconnect;
    private int endReconnect;


    @Override
    public String toString() {
        return "KoneSettings{" +
                "endian=" + endian +
                ", timeout=" + timeout +
                ", heartbeat=" + heartbeat +
                ", startReconnect=" + startReconnect +
                ", endReconnect=" + endReconnect +
                '}';
    }
}
