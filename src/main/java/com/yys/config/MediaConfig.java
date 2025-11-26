package com.yys.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;


@Order(0)
@Configuration("mediaConfig")
@ConfigurationProperties(prefix = "media")
@Data
public class MediaConfig {

    @Value("${media.id}")
    private String id;

    @Value("${media.ip}")
    private String ip;

    @Value("${media.http-port}")
    private String port;

    @Value("${media.secret}")
    private String secret;

    @Value("${media.rtp.enable}")
    private boolean rtpEnable;

    @Value("${media.rtp.port-range}")
    private String rtpPortRange;

    @Value("${media.rtp.send-port-range}")
    private String rtpSendPortRange;
    
    // ZLMediaKit 流媒体配置
    @Value("${media.stream-config.retry-count:5}")
    private Integer retryCount;
    
    @Value("${media.stream-config.rtp-type:0}")
    private Integer rtpType;
    
    @Value("${media.stream-config.timeout-sec:30}")
    private Integer timeoutSec;
    
    @Value("${media.stream-config.mp4-max-second:10}")
    private Integer mp4MaxSecond;
    
    @Value("${media.stream-config.enable-ts:true}")
    private Boolean enableTs;
    
    @Value("${media.stream-config.auto-close:true}")
    private Boolean autoClose;
    
    @Value("${media.stream-config.enable-hls:true}")
    private Boolean enableHls;
    
    @Value("${media.stream-config.enable-hls-fmp4:false}")
    private Boolean enableHlsFmp4;
    
    @Value("${media.stream-config.enable-mp4:false}")
    private Boolean enableMp4;
    
    @Value("${media.stream-config.enable-rtsp:false}")
    private Boolean enableRtsp;
    
    @Value("${media.stream-config.enable-rtmp:false}")
    private Boolean enableRtmp;
    
    @Value("${media.stream-config.enable-fmp4:false}")
    private Boolean enableFmp4;
    
    @Value("${media.stream-config.hls-demand:false}")
    private Boolean hlsDemand;
    
    @Value("${media.stream-config.rtsp-demand:false}")
    private Boolean rtspDemand;
    
    @Value("${media.stream-config.rtmp-demand:false}")
    private Boolean rtmpDemand;
    
    @Value("${media.stream-config.ts-demand:false}")
    private Boolean tsDemand;
    
    @Value("${media.stream-config.fmp4-demand:false}")
    private Boolean fmp4Demand;
    
    @Value("${media.stream-config.enable-audio:false}")
    private Boolean enableAudio;
    
    @Value("${media.stream-config.add-mute-audio:false}")
    private Boolean addMuteAudio;
    
    @Value("${media.stream-config.mp4-as-player:false}")
    private Boolean mp4AsPlayer;
}