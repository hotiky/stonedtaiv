package com.yys.controller.camera;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.yys.entity.camera.AiCameraSector;
import com.yys.entity.result.Result;
import com.yys.service.camera.AiCameraSectorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * @author LYJ
 * @version 1.0
 * @date 2025/8/27
 */
@RestController
@RequestMapping("/cameragroup")
@Slf4j
public class CameraGroupController {

    @Autowired
    private AiCameraSectorService cameraGroupService;

    /**
     * 创建摄像头分组
     * @param cameraGroup
     * @return
     */
    @PostMapping
    public Result addCameraGroup(@RequestBody AiCameraSector cameraGroup){

        boolean save = cameraGroupService.save(cameraGroup);
        if (save){
            return Result.success("添加成功",1,null);
        }else {
            return Result.error("添加失败");
        }
    }

    /**
     * 获取所有摄像头分组
     * @return
     */
    @GetMapping
    public Result getAllCameraGroup(){
        return Result.success("查询成功",1,cameraGroupService.list());
    }
    /**
     * 删除摄像头分组
     * @param id
     * @return
     */
    @GetMapping("/delete/{id}")
    public Result deleteCameraGroup(@PathVariable Integer id){
        boolean b = cameraGroupService.removeById(id);
        if (b){
            return Result.success("删除成功",1,null);
        }else {
            return Result.error("删除失败");
        }
    }

    /**
     * 更新摄像头分组信息（目前只有名称）
     * @param id
     * @param groupName
     * @return
     */
    @GetMapping("/update/{id}")
    public Result updateCameraGroup(
            @PathVariable Integer id,
            @RequestParam String groupName
    ){
        LambdaUpdateWrapper<AiCameraSector> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(AiCameraSector::getGroupId,id)
                .set(AiCameraSector::getGroupName,groupName);
        boolean b = cameraGroupService.update(wrapper);
        if (b){
            return Result.success("更新成功",1,null);
        }else {
            return Result.error("更新失败");
        }
    }

}
