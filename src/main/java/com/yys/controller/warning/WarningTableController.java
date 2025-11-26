package com.yys.controller.warning;


import com.alibaba.fastjson2.JSON;
import com.yys.entity.result.Result;
import com.yys.entity.warning.GetWarningSearch;
import com.yys.entity.warning.GetWarningSearchimg;
import com.yys.entity.warning.WarningTable;
import com.yys.service.warning.WarningTableService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/warningTable")
@CrossOrigin
public class WarningTableController {

    @Autowired
    private WarningTableService warningTableService;

    /**
     * 根据用户ID获取警报信息，并按某种规则排序
     * @param token 用户授权令牌，用于验证用户身份
     * @return 返回排序后的警报信息的JSON字符串，包含是否成功、警报数量和警报数据
     */
    @GetMapping("/getwarning")
    public String searchWithSort(@RequestHeader("Authorization") String token) {

        Integer userId = null;

        // 调用服务层方法，根据用户ID获取排序后的警报信息
        List<WarningTable> list = warningTableService.searchWithSort(userId);

        if (list == null) {
            // 如果没有获取到警报信息，返回失败信息
            return JSON.toJSONString(Result.success("暂无数据", 0, null));
        }
        // 返回成功信息，包含警报数量和警报数据
        return JSON.toJSONString(Result.success("获取成功", list.size(), list));
    }

    /**
     * 根据警报ID和用户ID查询警报信息
     * @param alertId 警报ID
     * @param token 用户授权令牌，用于验证用户身份
     * @return 返回查询到的警报信息的JSON字符串，包含是否成功、警报数量和警报数据
     */
    @GetMapping("/selectbytaskid")
    private String selectbytaskid(@RequestParam(value = "alertId") String alertId, @RequestHeader("Authorization") String token) {

        // 调用服务层方法，根据警报ID和用户ID查询警报信息
        WarningTable warningTable = warningTableService.searchByAlertId(alertId);
        if (warningTable != null) {
            // 如果查询到警报信息，返回成功信息
            return JSON.toJSONString(Result.success("获取成功", 1, warningTable));
        }
        // 如果没有查询到警报信息，返回失败信息
        return JSON.toJSONString(Result.success("获取失败", 0, warningTable));
    }

    /**
     * 查询警报列表，条件查询
     * @param getWarningSearchimg 包含搜索条件的对象，如图片文件、搜索文本等
     * @param token 用户授权令牌，用于验证用户身份
     * @return 返回搜索结果的JSON字符串，包含是否成功、总记录数和警报数据
     * @throws IOException 可能抛出的IO异常
     */
    @PostMapping("/selectwarningbyimg")
    public String searchWarnings(@ModelAttribute GetWarningSearchimg getWarningSearchimg,
                                 @RequestHeader("Authorization") String token) throws IOException {
        Integer userId = null;


        // 将 GetWarningSearchimg 的属性复制到 GetWarningSearch 对象中
        GetWarningSearch getWarningSearch = new GetWarningSearch();
        getWarningSearch.setSearchText(getWarningSearchimg.getSearchText());
        getWarningSearch.setUserId(userId);
        getWarningSearch.setAlertTypes(getWarningSearchimg.getAlertTypes());
        getWarningSearch.setCameraPosition(getWarningSearchimg.getCameraPosition());
        getWarningSearch.setStartTime(getWarningSearchimg.getStartTime());
        getWarningSearch.setEndTime(getWarningSearchimg.getEndTime());
        getWarningSearch.setPageNum(getWarningSearchimg.getPageNum());
        getWarningSearch.setPageSize(getWarningSearchimg.getPageSize());

        // 调整分页参数，将前端传来的页码减1（假设前端从1开始，后端从0开始）
        getWarningSearch.setPageNum(getWarningSearch.getPageNum() - 1);

        // 调用服务层方法，根据警报类型搜索警报信息
        Page<WarningTable> page = warningTableService.searchByAlertTypes(getWarningSearch);
        if (page.getContent().size() > 0) {
            // 如果有搜索结果，返回成功信息，包含总记录数和警报数据
            return JSON.toJSONString(Result.success("获取成功", Math.toIntExact(page.getTotalElements()), page.getContent()));
        }
        // 如果没有搜索结果，返回成功信息，但总记录数为0
        return JSON.toJSONString(Result.success("获取失败", 0, page.getContent()));
    }

    /**
     * 根据警报类型搜索警报信息
     * @param getWarningSearch 包含搜索条件的对象，如警报类型、分页信息等
     * @param token 用户授权令牌，用于验证用户身份
     * @return 返回搜索结果的JSON字符串，包含是否成功、总记录数和警报数据
     * @throws IOException 可能抛出的IO异常
     */
    @PostMapping("/selectwarning")
    public String searchWarnings(@RequestBody GetWarningSearch getWarningSearch,
                                 @RequestHeader("Authorization") String token) throws IOException {

        // 调整分页参数，将前端传来的页码减1（假设前端从1开始，后端从0开始）
        getWarningSearch.setPageNum(getWarningSearch.getPageNum() - 1);

        // 调用服务层方法，根据警报类型搜索警报信息
        Page<WarningTable> page = warningTableService.searchByAlertTypes(getWarningSearch);
        if (page.getContent().size() > 0) {
            // 如果有搜索结果，返回成功信息，包含总记录数和警报数据
            return JSON.toJSONString(Result.success("获取成功", Math.toIntExact(page.getTotalElements()), page.getContent()));
        }
        // 如果没有搜索结果，返回成功信息，但总记录数为0
        return JSON.toJSONString(Result.success("获取失败", 0, page.getContent()));
    }

    /**
     * 获取当天的顶级警报类型及其数量
     * @return 返回当天顶级警报类型的JSON字符串，包含是否成功、警报类型数量和警报类型数据
     */
    @GetMapping("/getTodayTopAlertTypes")
    public String getTodayTopAlertTypes() {
        // 调用服务层方法，获取当天的顶级警报类型
        Map<String, Map<String, Long>> topAlertTypes = warningTableService.getTodayTopAlertTypes();
        // 返回成功信息，包含警报类型数量和警报类型数据
        return JSON.toJSONString(Result.success("获取成功", topAlertTypes.size(), topAlertTypes));
    }

    /**
     * 获取过去7天的顶级警报类型及其数量
     * @return 返回过去7天顶级警报类型的JSON字符串，包含是否成功、警报类型数量和警报类型数据
     */
    @GetMapping("/getSevenTopAlertTypes")
    public String getSevenTopAlertTypes() {
        // 调用服务层方法，获取过去7天的顶级警报类型
        Map<String, Map<String, Long>> topAlertTypes = warningTableService.getSevenTopAlertTypes();
        // 返回成功信息，包含警报类型数量和警报类型数据
        return JSON.toJSONString(Result.success("获取成功", topAlertTypes.size(), topAlertTypes));
    }

    /**
     * 获取当月的顶级警报类型及其数量
     * @return 返回当月顶级警报类型的JSON字符串，包含是否成功、警报类型数量和警报类型数据
     */
    @GetMapping("/getMonthTopAlertTypes")
    public String getTopAlertTypes() {
        // 调用服务层方法，获取当月的顶级警报类型（方法名可能有误，实际是获取过去3天的数据）
        Map<String, Map<String, Long>> topAlertTypes = warningTableService.getThreeDayTopAlertTypes();
        // 返回成功信息，包含警报类型数量和警报类型数据
        return JSON.toJSONString(Result.success("获取成功", topAlertTypes.size(), topAlertTypes));
    }

    /**
     * 根据时间范围获取警报信息
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 返回指定时间范围内的警报信息的JSON字符串，包含是否成功、警报数量和警报数据
     */
    @GetMapping("/getWarningTableByTime")
    public String getWarningTableByTime(@RequestParam(value = "startTime") String startTime,
                                        @RequestParam(value = "endTime") String endTime){
        // 调用服务层方法，根据时间范围搜索警报信息
        List<WarningTable> warningTables = warningTableService.searchByTime(startTime, endTime);
        // 返回成功信息，包含警报数量和警报数据
        return JSON.toJSONString(Result.success("获取成功", warningTables.size(), warningTables));
    }

    /**
     * 根据用户ID获取警报类型
     * @param alertId 警报ID（未使用，可能是预留参数）
     * @param token 用户授权令牌，用于验证用户身份
     * @return 返回用户警报类型的JSON字符串，包含是否成功、警报类型数量和警报类型数据
     */
    @GetMapping("/getalertTypes")
    public String getalertTypes(String alertId,@RequestHeader("Authorization") String token){
        Integer userId = null;
        // 调用服务层方法，根据用户ID获取警报类型
        Map<String, Integer> alertTypes = warningTableService.getalertTypes(userId);
        // 返回成功信息，包含警报类型数量和警报类型数据
        return JSON.toJSONString(Result.success("获取成功", 1, alertTypes));
    }

    /**
     * 根据用户ID获取摄像头位置信息
     * @param alertId 警报ID（未使用，可能是预留参数）
     * @param token 用户授权令牌，用于验证用户身份
     * @return 返回摄像头位置信息的JSON字符串，包含是否成功、摄像头位置数量和摄像头位置数据
     */
    @GetMapping("/getcameraPosition")
    public String getcameraPosition(String alertId,@RequestHeader("Authorization") String token){
        Integer userId = null;

        // 调用服务层方法，根据用户ID获取摄像头位置信息
        Map<String, Integer> cameraPosition = warningTableService.getcameraPosition(userId);
        // 返回成功信息，包含摄像头位置数量和摄像头位置数据
        return JSON.toJSONString(Result.success("获取成功", 1, cameraPosition));
    }

    /**
     * 获取最近三天的警报数量统计
     * @param token 用户授权令牌，用于验证用户身份
     * @return 返回警报数量统计的JSON字符串，包含是否成功、统计信息
     */
    @PostMapping("/getcountforday")
    public String getcountforday(@RequestHeader("Authorization") String token) {
        Integer userId = null;

        // 获取当前日期、昨天日期和前天日期
        String todays = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String yesterdays = LocalDate.now().minusDays(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String beforeyesterdays = LocalDate.now().minusDays(2).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

        // 调用服务层方法，分别统计今天、昨天和前天的警报数量
        Integer today = warningTableService.getCountByDate(todays, todays);
        Integer yesterday = warningTableService.getCountByDate(yesterdays, yesterdays);
        Integer beforeyesterday = warningTableService.getCountByDate(beforeyesterdays, beforeyesterdays);

        // 创建统计结果的Map
        Map<String, Object> counts = new HashMap<>();
        counts.put("today", today); // 今天的警报数量
        counts.put("yesterday", yesterday); // 昨天的警报数量
        counts.put("beforeyesterday", beforeyesterday); // 前天的警报数量

        // 计算昨天与前天的警报数量变化百分比
        double yesterdayChange = 0.0;
        if (beforeyesterday != null && beforeyesterday != 0) {
            yesterdayChange = ((double) yesterday - beforeyesterday) / beforeyesterday * 100;
        }
        counts.put("yesterday-before", String.format("%.2f", yesterdayChange));

        // 计算今天与昨天的警报数量变化百分比
        double todayChange = 0.0;
        if (yesterday != null && yesterday != 0) {
            todayChange = ((double) today - yesterday) / yesterday * 100;
        }
        counts.put("day-yesterday", String.format("%.2f", todayChange));

        // 返回成功信息，包含统计结果
        return JSON.toJSONString(Result.success("获取成功", 1, counts));
    }

    @PostMapping("/deleteByIds")
    public String deleteByIds(@RequestBody Map<String, Object> requestBody) {

        List<String> ids = (List<String>) requestBody.get("ids");
        // 调用服务层方法，根据ID列表删除警报信息
        boolean result = warningTableService.deleteWarngingTalbeByIds(ids);

        if (result) {
            try {
                Thread.sleep(1100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return JSON.toJSONString(Result.success(200, "删除成功", ids.size(), null));
        }
        return JSON.toJSONString(Result.success("删除失败", 0, null));
    }

}

