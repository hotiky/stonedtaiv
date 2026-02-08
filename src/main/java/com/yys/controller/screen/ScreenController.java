package com.yys.controller.screen;

import com.alibaba.fastjson2.JSON;
import com.yys.entity.result.Result;
import com.yys.entity.warning.WarningTable;
import com.yys.service.camera.AiCameraService;
import com.yys.service.warning.WarningTableService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@CrossOrigin
@RestController
@RequestMapping("/screen")
public class ScreenController {

    @Autowired
    private WarningTableService warningTableService;

    @Autowired
    private AiCameraService aiCameraService;


    /**
     * 设备统计
     * @return 返回排序后的警报信息的JSON字符串，包含是否成功、警报数量和警报数据
     */
    @PostMapping("/getCamerastus")
    public String getCamerastus() {
        // 单用户模式，直接查询所有摄像头
        int Camerasum = aiCameraService.selectAicameralist();
        int working = aiCameraService.selectWorkingCamera();

        // 计算工作中的摄像头占比
        String rate = "";
        Map<String, Object> map = new HashMap<>();
        map.put("Camerasum", Camerasum);
        map.put("working", working);
        if (Camerasum != 0) {
            double num = ((double) working) / Camerasum;
            rate = String.format("%.2f%%", num * 100);
            map.put("rate", rate);
        } else {
            // 没有摄像头，返回提示信息
            return JSON.toJSONString(Result.success("还未添加摄像头",0,map));
        }

        // 返回状态信息
        return JSON.toJSONString(Result.success("获取成功",1,map));
    }


    /**
     * 实时告警事件
     * @return 返回排序后的警报信息的JSON字符串，包含是否成功、警报数量和警报数据
     */
    @PostMapping("/getwarning")
    public String searchWithSort() {
        // 单用户模式，直接查询所有告警信息
        List<WarningTable> list = warningTableService.searchWithSort(null);

        if (list == null) {
            // 如果没有获取到警报信息，返回失败信息
            return JSON.toJSONString(Result.success("暂无数据", 0, null));
        }
        // 返回成功信息，包含警报数量和警报数据
        return JSON.toJSONString(Result.success("获取成功", list.size(), list));
    }

    /**
     * 预警类型占比
     * @return 返回用户警报类型的JSON字符串，包含是否成功、警报类型数量和警报类型数据
     */
    @PostMapping("/getalertTypes")
    public String getalertTypes(@RequestBody Map<String, Object> requestBody) {
        Integer Nums = (Integer) requestBody.get("Nums");
        
        // 单用户模式，直接查询所有警报类型
        Map<String, Integer> alertTypes = warningTableService.getalertTypes(null);

        Map<String, Integer> processedData = processTopFour(alertTypes, (Nums-1));
        // 返回成功信息，包含警报类型数量和警报类型数据
        return JSON.toJSONString(Result.success("获取成功", 1, processedData));
    }

    /**
     * 摄像头布控预警占比统计
     *
     * @return JSON格式的响应字符串，包含摄像头位置信息
     */
    @PostMapping("/getcameraPosition")
    public String getcameraPosition(@RequestBody Map<String, Object> requestBody) {
        Integer Nums = (Integer) requestBody.get("Nums");
        
        // 单用户模式，直接查询所有摄像头位置信息
        Map<String, Integer> cameraPosition = warningTableService.getcameraPosition(null);

        // 处理数据，只保留前四条，其余聚合到"其他"
        Map<String, Integer> processedData = processTopFour(cameraPosition, (Nums-1));

        // 返回包含处理后摄像头位置信息的JSON字符串
        return JSON.toJSONString(Result.success("获取成功", 1, processedData));
    }

    /**
     * 获取今天预警数量
     *
     * @return JSON格式的响应字符串，包含摄像头位置信息
     */
    @PostMapping("/countWarningsToday")
    public String countWarningsToday() {
        // 单用户模式，直接查询所有当天预警数量
        Map<String, Long> warningsByHour = warningTableService.countWarningsToday(null);
        
        // 返回包含预警数量统计信息的JSON字符串
        return JSON.toJSONString(Result.success("获取成功", 1, warningsByHour));
    }

    /**
     * 获取七天预警数量
     *
     * @return JSON格式的响应字符串，包含摄像头位置信息
     */
    @PostMapping("/countWarningsLastSevenDays")
    public String countWarningsLastSevenDays() {
        // 单用户模式，直接查询所有七天预警数量
        Map<String, Long> cameraPosition = warningTableService.countWarningsLastSevenDays(null);

        // 返回包含摄像头位置信息的JSON字符串
        return JSON.toJSONString(Result.success("获取成功", 1, cameraPosition));
    }

    /**
     * 获取一个月的预警数量
     *
     * @return JSON格式的响应字符串，包含摄像头位置信息
     */
    @PostMapping("/countWarningsLastMonth")
    public String countWarningsLastMonth() {
        // 单用户模式，直接查询所有一个月预警数量
        Map<String, Long> cameraPosition = warningTableService.countWarningsLastMonth(null);

        // 返回包含摄像头位置信息的JSON字符串
        return JSON.toJSONString(Result.success("获取成功", 1, cameraPosition));
    }



    /**
     * 本月预警事件前十统计
     *
     * @return JSON格式的响应字符串，包含摄像头位置信息
     */
    @PostMapping("/getTopAlertMonthTypes")
    public String getTopAlertMonthTypes() {
        // 单用户模式，直接查询所有本月预警事件
        Map<String, Long> cameraPosition = warningTableService.getTopAlertMonthTypes(10, null);

        // 返回包含摄像头位置信息的JSON字符串
        return JSON.toJSONString(Result.success("获取成功", 1, cameraPosition));
    }


    /**
     * 视频标签
     *
     * @return JSON格式的响应字符串，包含摄像头位置信息
     */
    @PostMapping("/getTopAlertTypes")
    public String getTopAlertTypes(@RequestBody Map<String, Object> requestBody) {
        Integer Nums = (Integer) requestBody.get("Nums");

        // 单用户模式，直接查询所有视频标签
        List<Map<String, Object>> cameraPosition = warningTableService.getTopAlertTypes(Nums, null);

        // 返回包含摄像头位置信息的JSON字符串
        return JSON.toJSONString(Result.success("获取成功", 1, cameraPosition));
    }

    // 用户组相关功能已移除，适用于单用户模式




    /**
     * 处理数据，只保留前四条，其余聚合到"其他"
     *
     * @param originalData 原始数据
     * @return 处理后的数据
     */
    private Map<String, Integer> processTopFour(Map<String, Integer> originalData,int num) {
        // 创建新的LinkedHashMap以保持顺序
        Map<String, Integer> result = new LinkedHashMap<>();

        // 按值降序排序，取前四条
        originalData.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(num)
                .forEach(entry -> result.put(entry.getKey(), entry.getValue()));

        // 计算其他项的总和
        int othersSum = originalData.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .skip(num)
                .mapToInt(Map.Entry::getValue)
                .sum();

        // 如果有其他项，添加到结果中
        if (othersSum > 0) {
            result.put("其他", Integer.valueOf(othersSum));
        }

        return result;
    }


}
