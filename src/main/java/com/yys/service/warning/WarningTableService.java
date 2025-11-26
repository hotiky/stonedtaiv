package com.yys.service.warning;


import com.yys.entity.warning.GetWarningSearch;
import com.yys.entity.warning.WarningTable;
import org.springframework.data.domain.Page;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public interface WarningTableService {

    WarningTable saveWarningTable(WarningTable warningTable);

    WarningTable getWarningTable(String Id) throws IOException;

    WarningTable searchByAlertId(String alertId);

    List<WarningTable> searchWithSort(Integer userId);

    Page<WarningTable> searchByAlertTypes(GetWarningSearch getWarningSearch);

    List<WarningTable> searchByTime(String startTime, String endTime);

    List<WarningTable> searchByTimeTaskId(List<String> taskIds, String startTime, String endTime);

    Map<String, Map<String, Long>> getSevenTopAlertTypes();

    Map<String, Map<String, Long>> getThreeDayTopAlertTypes();

    Map<String, Map<String, Long>> getTodayTopAlertTypes();

    Map<String, Integer> getalertTypes(Integer userId);

    Map<String, Integer> getcameraPosition(Integer userId);

    Integer getCountByDate( String startDate, String endDate);

    boolean deleteWarngingTalbeByIds(List<String> ids);

    Map<String, Long> countWarningsToday(Integer userId);

    Map<String, Long> countWarningsLastSevenDays(Integer userId);

    Map<String, Long> countWarningsLastMonth(Integer userId);

    Map<String, Long> getTopAlertMonthTypes(int limit,Integer groupId);

    List<Map<String, Object>> getTopAlertTypes(int limit, Integer groupId);

}
