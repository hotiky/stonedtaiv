package com.yys.service.zlm;


import com.yys.entity.zlm.AiZlm;

import java.util.Map;

public interface ZlmediakitService {

    //预览视频
    String getVideo(AiZlm aiZlm);

    //添加摄像头流
    AiZlm addVideo(AiZlm aiZlm);

    //删除摄像头流
    boolean deleteVideo(AiZlm aiZlm);

    //获取播放流信息
    String getPlayUrl(AiZlm aiZlm);

    //判断流是否在线
    boolean getZlmkey(AiZlm aiZlm);

    String getImg(String videoStream);

    // 获取视频信息
    Map<String, Object> getVideoMsg(AiZlm aiZlm);

}
