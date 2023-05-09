package com.teravin.kone.integration.rcgif.app.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Service
public class SchedulerService {

    @Autowired
    private ScheduledExecutorService scheduledExecutorService;

    private ScheduledFuture<?> scheduledFuture;

    public void heartBeatScheduler(Runnable function, int interval) {
        scheduledFuture = scheduledExecutorService.scheduleAtFixedRate(function, interval, interval, TimeUnit.MILLISECONDS);
    }

    public void reconnectionScheduler(Runnable function, int delay) {
        scheduledFuture = scheduledExecutorService.schedule(function, delay, TimeUnit.MILLISECONDS);
    }

    public void stopScheduler(){
        if (scheduledFuture != null) {
            scheduledFuture.cancel(true);
        }
    }

}
