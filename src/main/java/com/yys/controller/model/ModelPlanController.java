package com.yys.controller.model;

import com.alibaba.fastjson2.JSON;
import com.yys.entity.lable.LableResult;
import com.yys.entity.model.AiModel;
import com.yys.entity.model.AiModelType;
import com.yys.entity.model.ModelPlan;
import com.yys.entity.result.Result;
import com.yys.service.model.AiModelService;
import com.yys.service.model.ModelPlanService;
import com.yys.service.stream.StreamService;
import com.yys.service.task.DetectionTaskService;
import com.yys.util.textimgUtil;
import lombok.SneakyThrows;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;


@RestController
@RequestMapping(value = "/plan",produces = "application/json;charset=UTF-8")
@CrossOrigin
public class ModelPlanController {

    private static final Logger logger = LoggerFactory.getLogger(ModelPlanController.class);



    @Value("${stream.upload-img}")
    private String upload_img;

    @Autowired
    private StreamService streamService;

    @Autowired
    private ModelPlanService modelPlanService;

    @Autowired
    private AiModelService aiModelService;

    @GetMapping("/getPlans")
    public String getPlans(@RequestParam(value = "scene", required = false) String scene,
                           @RequestParam(value = "keyword", required = false) String keyword) {
        List<ModelPlan> list = modelPlanService.getMainMsgList(scene,keyword);
        if (list != null){
            return JSON.toJSONString(Result.success("获取成功",list.size(),list));
        }
        return JSON.toJSONString(Result.success("获取失败",0,list));
    }

    @GetMapping("/getModelPlanbyid")
    public String getModelPlan(@RequestParam(value = "Id", required = false) Integer Id) {
        ModelPlan modelPlan = modelPlanService.getById(Id);
        if (modelPlan != null){
            return JSON.toJSONString(Result.success("获取成功",1,modelPlan));
        }
        return JSON.toJSONString(Result.success("获取失败",0,modelPlan));

    }

    @GetMapping("/getModelTypes")
    public String getModelTypes(){
        List<AiModelType> rs = modelPlanService.getModelTypes();
        if (rs != null){
            return JSON.toJSONString(Result.success("获取成功",rs.size(),rs));
        }
        return JSON.toJSONString(Result.success("获取失败",0,rs));
    }



    /**
     * 上传图片并预测结果.
     * @param imgFile 上传的图片文件
     * @param Id 模型商城id
     * @return 处理结果
     */
    @SneakyThrows
    @PostMapping("/getImgMsg")
    public String getImgMsg(@RequestParam("file") MultipartFile imgFile,
                            @RequestParam("Id") Integer Id) {

        ModelPlan modelPlan = modelPlanService.getById(Id);

        Integer id = Integer.valueOf(modelPlan.getModelId());

        AiModel aiModels = aiModelService.getById(id);

        String label =  aiModels.getModel();
        // 创建目标文件夹
        File folder = new File(upload_img);
        if (!folder.exists()) {
            folder.mkdirs();
        }

        // 获取文件名
        String fileName = imgFile.getOriginalFilename();

        // 定义保存路径
        Path targetPath = Paths.get(upload_img, fileName);

        // 将文件保存到指定路径
        Files.write(targetPath, imgFile.getBytes());

        File img = new File(String.valueOf(targetPath));

        List<String> list=streamService.getimgmsg(label,img);

        if (list.isEmpty()){
            return JSON.toJSONString(Result.success(200, "未检测到目标，请重新上传！",1, "解析失败，未检测到目标，请重新上传！"));
        }

        LableResult lableResult = textimgUtil.getText(list);

        return JSON.toJSONString(Result.success(200, "解析成功",1, lableResult));
    }
    //卸载商城文件
    @GetMapping("/unload")
    public String unload(@RequestParam("Id") Integer Id){

        //删除模型管理记录
        if (!modelPlanService.removeById(Id)){
            return JSON.toJSONString(Result.success(500, "删除数据库记录失败！",1, "删除失败"));
        }

        //删除模型记录
        if (!aiModelService.removeById(Id)){
            return JSON.toJSONString(Result.success(500, "删除模型管理记录失败！",1, "删除失败"));
        }


        return JSON.toJSONString(Result.success(200, "卸载成功",1, "卸载成功"));
    }

    /**
     * 获取所有模型列表
     * @return 处理结果
     */
    @RequestMapping("/selectAimodels")
    public String selectAimodels() {
        List<AiModel> list = modelPlanService.selectAimodels();
        if (list != null) {
            return JSON.toJSONString(Result.success("获取成功",list.size(),list));
        }
        return JSON.toJSONString(Result.success("获取失败",0,list));
    }
}
