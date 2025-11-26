package com.yys.service.warning;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.Result;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.aggregations.StringTermsAggregate;
import co.elastic.clients.elasticsearch._types.aggregations.StringTermsBucket;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import co.elastic.clients.elasticsearch.core.*;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.json.JsonData;
import com.yys.entity.warning.GetWarningSearch;
import com.yys.entity.warning.WarningTable;
import com.yys.util.MinioUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;


@Service
public class WarningTableServiceImpl implements WarningTableService {

    private static final Logger logger = LoggerFactory.getLogger(WarningTableService.class);

    @Value("${stream.warningindex}")
    private String esIndex;

    @Autowired
    private ElasticsearchClient esClient;

    @Autowired
    private MinioUtil minioUtil;

    /**
     * 保存警告信息到数据库
     *
     * @param warningTable 要保存的警告信息表对象
     * @return 保存后的警告信息表对象，如果保存失败则返回null
     *
     * 此方法首先检查传入的警告信息表对象是否为null，如果为null，则记录错误日志并抛出非法参数异常
     * 接着，为警告信息表对象生成一个相机ID，并尝试将其保存到数据库中
     * 如果保存过程中出现异常，则记录错误日志并返回null
     */
    @Override
    public WarningTable saveWarningTable(WarningTable warningTable) {
        // 参数校验
        if (warningTable == null) {
            logger.error("参数为空");
            throw new IllegalArgumentException("参数为空");
        }
        try {
            warningTable.setAlertId(generateCameraId());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        try {
            // 构建 IndexRequest
            IndexRequest<WarningTable> request = IndexRequest.of(builder -> builder
                    .index(esIndex) // 设置索引名称
                    .id(warningTable.getId())
                    .document(warningTable) // 设置文档数据
            );

            IndexResponse response = esClient.index(request);
            if (response.result() == Result.Created) {
                logger.info("保存成功，新创建记录");
                return warningTable;
            } else if (response.result() == Result.Updated) {
                logger.info("保存成功，更新记录");
                return warningTable;
            } else {
                logger.warn("保存失败");
                return null;
            }


        } catch (Exception e) {
            logger.error("保存es索引出错", e);
            return null;
        }
    }

    @Override
    public WarningTable getWarningTable(String Id) throws IOException {
        GetRequest request = GetRequest.of(req -> req
                .index(esIndex)
                .id(Id)
        );

        // 执行 Get 请求
        GetResponse<WarningTable> response = esClient.get(request, WarningTable.class);

        // 检查文档是否存在
        if (response.found()) {
            WarningTable warningTable = response.source();
            return warningTable;
        } else {
            logger.warn("未找到匹配的警告信息");
            return null;
        }
    }

    /**
     * 根据警告ID查询警告信息
     *
     * @param alertId 警告ID
     * @return 匹配警告ID的警告信息表对象，如果找不到则返回null
     *
     * 此方法首先检查传入的警告ID是否为null，如果为null，则记录错误日志并抛出非法参数异常
     * 接着，尝试根据警告ID查询数据库中的警告信息
     * 如果查询过程中出现异常，则记录错误日志并返回null
     */
    @Override
    public WarningTable searchByAlertId(String alertId) {
        // 创建搜索请求
        SearchRequest request = SearchRequest.of(req -> req
                .index(esIndex)
                .query(q -> q
                        .bool(b -> b
                                .must(m1 -> m1
                                        .term(t1 -> t1
                                                .field("alertId")
                                                .value(alertId)
                                        )
                                )
                        )
                )
        );

        // 执行搜索请求
        SearchResponse<WarningTable> response = null;
        try {
            response = esClient.search(request, WarningTable.class);
        } catch (IOException e) {
            logger.error("查询es索引出错", e);
        }

        // 获取搜索结果
        List<Hit<WarningTable>> hits = response.hits().hits();
        if (!hits.isEmpty()) {
            Hit<WarningTable> hit = hits.get(0);
            WarningTable warningTable = hit.source();
            return warningTable;
        } else {
            logger.warn("未找到匹配的警告信息");
            return null;
        }
    }

    /**
     * 查询所有警告信息，并按照警告时间降序排序
     *
     * @return 排序后的警告信息列表，如果列表为空则返回null
     *
     * 此方法首先定义一个分页请求，用于获取最多5条记录
     * 然后，尝试查询数据库中所有警告信息，并按照警告时间降序排序
     * 如果查询结果为空，则返回null；否则，返回查询结果
     */
    @Override
    public List<WarningTable> searchWithSort(Integer userId) {
        // 创建搜索请求
        SearchRequest request = SearchRequest.of(req -> req
                .index(esIndex)
                .size(5)
                .query(q -> {
                    if (userId != null) {
                        // 如果 userId 不为 null，则添加 userId 查询条件
                        return q.term(t -> t
                                .field("userId")
                                .value(userId.toString())
                        );
                    } else {
                        // 如果 userId 为 null，则匹配所有文档
                        return q.matchAll(m -> m);
                    }
                })
                .sort(s -> s.field(f -> f.field("alertTime").order(SortOrder.Desc)))
        );

        try {
            // 执行搜索请求
            SearchResponse<WarningTable> response = esClient.search(request, WarningTable.class);

            // 获取搜索结果
            List<Hit<WarningTable>> hits = response.hits().hits();
            if (!hits.isEmpty()) {
                return hits.stream()
                        .map(Hit::source)
                        .collect(Collectors.toList());
            } else {
                logger.warn("未找到匹配的警告信息");
                return Collections.emptyList();
            }
        } catch (IOException e) {
            logger.error("查询es索引出错", e);
            return Collections.emptyList();
        }
    }


    @Override
    public Map<String, Integer> getalertTypes(Integer userId) {
        // 创建聚合查询请求
        SearchRequest request = SearchRequest.of(req -> req
                .index(esIndex)
                .size(0)  // 不返回文档内容，只返回聚合结果
                .query(q -> {
                    if (userId != null) {
                        // 如果 userId 不为 null，则添加 userId 查询条件
                        return q.bool(b -> b
                                .filter(f -> f
                                        .term(t -> t
                                                .field("userId")
                                                .value(userId.toString())
                                        )
                                )
                        );
                    } else {
                        // 如果 userId 为 null，则匹配所有文档
                        return q.matchAll(m -> m);
                    }
                })
                .aggregations("unique_alert_types", agg -> agg
                        .terms(t -> t
                                .field("alertType.keyword")
                                .size(10000)
                        )
                )
        );

        // 执行搜索请求
        SearchResponse<Object> response = null;
        try {
            response = esClient.search(request, Object.class);
        } catch (IOException e) {
            logger.error("查询es索引出错", e);
            return Collections.emptyMap();
        }

        Map<String, Integer> alertTypeCountMap = new LinkedHashMap<>();
        if (response != null && response.aggregations() != null) {
            // 获取字符串类型的 terms 聚合结果
            StringTermsAggregate termsAggregate = response.aggregations()
                    .get("unique_alert_types")
                    .sterms();

            // 遍历 buckets
            termsAggregate.buckets().array().forEach(bucket -> {
                String key = bucket.key().stringValue();
                long docCount = bucket.docCount();
                alertTypeCountMap.put(key, (int) docCount);
            });
        }

        return alertTypeCountMap;
    }


    @Override
    public Map<String, Integer> getcameraPosition(Integer userId) {
        // 创建聚合查询请求
        SearchRequest request = SearchRequest.of(req -> req
                .index(esIndex)
                .size(0)  // 不返回文档内容，只返回聚合结果
                .query(q -> {
                    if (userId != null) {
                        // 如果 userId 不为 null，则添加 userId 查询条件
                        return q.bool(b -> b
                                .filter(f -> f
                                        .term(t -> t
                                                .field("userId")
                                                .value(userId.toString())
                                        )
                                )
                        );
                    } else {
                        // 如果 userId 为 null，则匹配所有文档
                        return q.matchAll(m -> m);
                    }
                })
                .aggregations("unique_camera_positions", agg -> agg
                        .terms(t -> t
                                .field("cameraPosition.keyword")
                                .size(10000)
                        )
                )
        );

        // 执行搜索请求
        SearchResponse<Object> response = null;
        try {
            response = esClient.search(request, Object.class);
        } catch (IOException e) {
            logger.error("查询es索引出错", e);
            return Collections.emptyMap();
        }

        Map<String, Integer> cameraPositionCountMap = new LinkedHashMap<>();
        if (response != null && response.aggregations() != null) {
            // 获取字符串类型的 terms 聚合结果
            StringTermsAggregate termsAggregate = response.aggregations()
                    .get("unique_camera_positions")
                    .sterms();

            // 遍历 buckets
            termsAggregate.buckets().array().forEach(bucket -> {
                String key = bucket.key().stringValue();
                long docCount = bucket.docCount();
                cameraPositionCountMap.put(key, (int) docCount);
            });
        }

        return cameraPositionCountMap;
    }

    /**
     * 通用方法：按用户ID和日期范围统计记录数量
     */
    @Override
    public Integer getCountByDate( String startDate, String endDate) {


        // 构建查询请求
        SearchRequest request = SearchRequest.of(req -> req
                .index(esIndex)
                .size(0) // 只需要数量
                .query(q -> q
                        .bool(b -> b
                                .filter(f2 -> f2
                                        .range(r -> r
                                                .field("alertTime")
                                                .gte(JsonData.of(startDate + " 00:00:00"))
                                                .lte(JsonData.of(endDate + " 23:59:59"))
                                        )
                                )
                        )
                )
        );

        try {
            SearchResponse<Void> response = esClient.search(request, Void.class);
            int total = (int) response.hits().total().value();
            return total;
        } catch (IOException e) {
            logger.error("查询预警数量出错", e);
            return 0;
        }
    }
    @Override
    public Page<WarningTable> searchByAlertTypes(GetWarningSearch getWarningSearch) {
        try {
            // 初始化 BoolQuery
            BoolQuery.Builder boolQueryBuilder = new BoolQuery.Builder();

            // 提取搜索条件参数
            String startTime = getWarningSearch.getStartTime();
            String endTime = getWarningSearch.getEndTime();
            String searchText = getWarningSearch.getSearchText();
            List<String> alertTypes = getWarningSearch.getAlertTypes();
            List<String> cameraPosition = getWarningSearch.getCameraPosition();
            Integer userId = getWarningSearch.getUserId();

            int pageNum = getWarningSearch.getPageNum();
            int pageSize = getWarningSearch.getPageSize();

            // 时间范围查询
            if (startTime != null && !startTime.isEmpty() && endTime != null && !endTime.isEmpty()) {
                RangeQuery rangeQuery = QueryBuilders.range()
                        .field("alertTime")
                        .gte(JsonData.of(startTime))
                        .lte(JsonData.of(endTime))
                        .build();
                boolQueryBuilder.must(rangeQuery._toQuery());
            }

            // 多字段匹配查询
            if (searchText != null && !searchText.isEmpty()) {
                MultiMatchQuery multiMatchQuery = QueryBuilders.multiMatch()
                        .query(searchText)
                        .fields("cameraPosition", "monitoringTask", "alertType", "videoTags")
                        .build();
                boolQueryBuilder.must(multiMatchQuery._toQuery());
            }

            // 告警类型查询
            if (alertTypes != null && !alertTypes.isEmpty()) {
                TermsQuery termsQuery = QueryBuilders.terms()
                        .field("alertType.keyword")
                        .terms(t -> t.value(alertTypes.stream().map(FieldValue::of).collect(Collectors.toList())))
                        .build();
                boolQueryBuilder.must(termsQuery._toQuery());
            }

            // 摄像机点位查询
            if (cameraPosition != null && !cameraPosition.isEmpty()) {
                TermsQuery termsQuery = QueryBuilders.terms()
                        .field("cameraPosition.keyword")
                        .terms(t -> t.value(cameraPosition.stream().map(FieldValue::of).collect(Collectors.toList())))
                        .build();
                boolQueryBuilder.must(termsQuery._toQuery());
            }

            // 用户ID查询
            if (userId != null) {
                TermQuery termQuery = QueryBuilders.term()
                        .field("userId")
                        .value(userId.toString())
                        .build();
                boolQueryBuilder.must(termQuery._toQuery());
            }

            // 构建查询请求
            SearchRequest searchRequest = SearchRequest.of(s -> s
                    .index(esIndex)
                    .query(boolQueryBuilder.build()._toQuery())
                    .from(pageNum * pageSize)
                    .size(pageSize)
                    .sort(so -> so
                            .field(f -> f
                                    .field("alertTime")
                                    .order(SortOrder.Desc)
                            )
                    )
            );

            // 执行查询
            SearchResponse<WarningTable> response = esClient.search(searchRequest, WarningTable.class);

            // 处理查询结果
            List<WarningTable> warningList = new ArrayList<>();
            for (Hit<WarningTable> hit : response.hits().hits()) {
                warningList.add(hit.source());
            }

            // 构建分页结果
            long totalHits = response.hits().total() != null ? response.hits().total().value() : 0;
            return new PageImpl<>(warningList, PageRequest.of(pageNum, pageSize), totalHits);

        } catch (Exception e) {
            e.printStackTrace();
            return Page.empty();
        }
    }

    @Override
    public List<WarningTable> searchByTime(String startTime, String endTime) {

        // 初始化 BoolQuery
        BoolQuery.Builder boolQueryBuilder = new BoolQuery.Builder();

        // 时间范围查询
        if (startTime != null && !startTime.isEmpty() && endTime != null && !endTime.isEmpty()) {
            RangeQuery rangeQuery = QueryBuilders.range()
                    .field("alertTime")
                    .gte(JsonData.of(startTime))
                    .lte(JsonData.of(endTime))
                    .build();
            boolQueryBuilder.must(rangeQuery._toQuery());
        }


        // 构建查询请求
        SearchRequest searchRequest = SearchRequest.of(s -> s
                .index(esIndex)
                .query(boolQueryBuilder.build()._toQuery())
                .sort(so -> so
                        .field(f -> f
                                .field("alertTime")
                                .order(SortOrder.Desc)
                        )
                )
        );

        // 执行查询
        SearchResponse<WarningTable> response = null;
        try {
            response = esClient.search(searchRequest, WarningTable.class);
        } catch (IOException e) {
            logger.error("查询告警信息失败", e);
            return Collections.emptyList();
        }

        // 处理查询结果
        List<WarningTable> warningList = response.hits().hits().stream()
                .map(Hit::source)
                .collect(Collectors.toList());

        return warningList;
    }

    @Override
    public List<WarningTable> searchByTimeTaskId(List<String> taskIds, String startTime, String endTime) {
        // 初始化 BoolQuery
        BoolQuery.Builder boolQueryBuilder = new BoolQuery.Builder();

        // 时间范围查询
        if (startTime != null && !startTime.isEmpty() && endTime != null && !endTime.isEmpty()) {
            RangeQuery rangeQuery = QueryBuilders.range()
                    .field("alertTime")
                    .gte(JsonData.of(startTime))
                    .lte(JsonData.of(endTime))
                    .build();
            boolQueryBuilder.must(rangeQuery._toQuery());
        }

        // monitoringTask集合查询
        if (taskIds != null && !taskIds.isEmpty()) {
            TermsQuery termsQuery = QueryBuilders.terms()
                    .field("monitoringTask.keyword")
                    .terms(t -> t.value(taskIds.stream().map(FieldValue::of).collect(Collectors.toList())))
                    .build();
            boolQueryBuilder.must(termsQuery._toQuery());
        }

        // 构建查询请求
        SearchRequest searchRequest = SearchRequest.of(s -> s
                .index(esIndex)
                .query(boolQueryBuilder.build()._toQuery())
                .sort(so -> so
                        .field(f -> f
                                .field("alertTime")
                                .order(SortOrder.Desc)
                        )
                )
        );

        // 执行查询
        SearchResponse<WarningTable> response = null;
        try {
            response = esClient.search(searchRequest, WarningTable.class);
        } catch (IOException e) {
            logger.error("查询告警信息失败", e);
            return Collections.emptyList();
        }

        // 处理查询结果
        List<WarningTable> warningList = response.hits().hits().stream()
                .map(Hit::source)
                .collect(Collectors.toList());

        return warningList;
    }


    @Override
    public Map<String, Map<String, Long>> getSevenTopAlertTypes() {
        // 获取当前时间
        LocalDateTime now = LocalDateTime.now();
        // 计算七天前的时间
        LocalDateTime sevenDaysAgo = now.minusDays(7);
        // 格式化时间
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String startTime = sevenDaysAgo.atZone(ZoneId.systemDefault()).format(formatter);
        String endTime = now.atZone(ZoneId.systemDefault()).format(formatter);

        // 构建查询请求
        SearchRequest request = SearchRequest.of(s -> s
                .index(esIndex)
                .query(q -> q.range(r -> r.field("alertTime")
                        .gte(JsonData.of(startTime))
                        .lt(JsonData.of(endTime))))
        );

        // 执行查询
        SearchResponse<WarningTable> response = null;
        try {
            response = esClient.search(request, WarningTable.class);
        } catch (IOException e) {
            logger.error("查询失败", e);
            return new HashMap<>();
        }

        // 处理查询结果
        List<WarningTable> warningTables = new ArrayList<>();
        for (Hit<WarningTable> hit : response.hits().hits()) {
            warningTables.add(hit.source());
        }


        // 创建一个Map来存储统计结果
        Map<String, Long> warningsCountByDate = new HashMap<>();

        // 遍历查询结果，统计每个日期的预警数量
        for (WarningTable warningTable : warningTables) {
            LocalDate alertDate = LocalDate.parse(warningTable.getAlertTime(), formatter);
            String dateKey = alertDate.toString();
            warningsCountByDate.put(dateKey, warningsCountByDate.getOrDefault(dateKey, 0L) + 1);
        }

        // 获取过去七天的日期列表
        LocalDate today = LocalDate.now();
        List<String> lastSevenDays = Stream.iterate(today.minusDays(6), date -> date.plusDays(1))
                .limit(7)
                .map(LocalDate::toString)
                .collect(Collectors.toList());

        // 将统计结果与日期列表合并，确保没有预警的日期补0
        Map<String, Long> finalResult = lastSevenDays.stream()
                .collect(Collectors.toMap(
                        date -> date,
                        date -> warningsCountByDate.getOrDefault(date, 0L)
                ));

        // 创建一个Map来存储最终结果
        Map<String, Map<String, Long>> result = new HashMap<>();
        result.put("预警数量", finalResult);

        return result;
    }


    @Override
    public Map<String, Map<String, Long>> getThreeDayTopAlertTypes() {
        // 获取当前时间
        LocalDateTime now = LocalDateTime.now();
        // 计算30天前的时间
        LocalDateTime thirtyDaysAgo = now.minusDays(30);
        // 格式化时间
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String startTime = thirtyDaysAgo.atZone(ZoneId.systemDefault()).format(formatter);
        String endTime = now.atZone(ZoneId.systemDefault()).format(formatter);

        // 构建查询请求
        SearchRequest request = SearchRequest.of(s -> s
                .index(esIndex)
                .query(q -> q.range(r -> r.field("alertTime")
                        .gte(JsonData.of(startTime))
                        .lt(JsonData.of(endTime))))
        );

        // 执行查询
        SearchResponse<WarningTable> response = null;
        try {
            response = esClient.search(request, WarningTable.class);
        } catch (IOException e) {
            logger.error("查询失败", e);
            return new HashMap<>();
        }

        if (response == null || response.hits() == null || response.hits().hits() == null) {
            return new HashMap<>();
        }

        // 处理查询结果
        List<WarningTable> warningTables = new ArrayList<>();
        for (Hit<WarningTable> hit : response.hits().hits()) {
            warningTables.add(hit.source());
        }

        // 创建一个Map来存储统计结果
        Map<String, Long> warningsCountByInterval = new TreeMap<>();

        // 遍历查询结果，统计每个时间间隔的预警数量
        for (WarningTable warningTable : warningTables) {
            LocalDate alertDate = LocalDate.parse(warningTable.getAlertTime(), formatter);
            String intervalKey = getIntervalKey(thirtyDaysAgo, alertDate, 3);
            warningsCountByInterval.put(intervalKey, warningsCountByInterval.getOrDefault(intervalKey, 0L) + 1);
        }

        // 获取过去30天的日期列表，按每三天为一个间隔
        List<String> intervals = generateIntervals(thirtyDaysAgo, now, 3);

        // 将统计结果与日期列表合并，确保没有预警的时间间隔补0
        Map<String, Long> finalResult = intervals.stream()
                .collect(Collectors.toMap(
                        interval -> interval,
                        interval -> warningsCountByInterval.getOrDefault(interval, 0L)
                ));

        // 创建一个Map来存储最终结果
        Map<String, Map<String, Long>> result = new HashMap<>();
        result.put("预警数量", finalResult);

        return result;
    }

    @Override
    public Map<String, Map<String, Long>> getTodayTopAlertTypes() {
        // 获取当前时间
        LocalDateTime now = LocalDateTime.now();
        // 获取当天的开始时间
        LocalDateTime todayStart = now.toLocalDate().atStartOfDay();
        // 获取当天的结束时间
        LocalDateTime todayEnd = todayStart.plusDays(1).minusSeconds(1);
        // 格式化时间
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String startTime = todayStart.atZone(ZoneId.systemDefault()).format(formatter);
        String endTime = todayEnd.atZone(ZoneId.systemDefault()).format(formatter);

        // 构建查询请求
        SearchRequest request = SearchRequest.of(s -> s
                .index(esIndex)
                .query(q -> q.range(r -> r.field("alertTime")
                        .gte(JsonData.of(startTime))
                        .lt(JsonData.of(endTime))))
        );

        // 执行查询
        SearchResponse<WarningTable> response = null;
        try {
            response = esClient.search(request, WarningTable.class);
        } catch (Exception e) {
            logger.error("查询失败", e);
            return new HashMap<>();
        }

        if (response == null || response.hits() == null || response.hits().hits() == null) {
            return new HashMap<>();
        }

        // 处理查询结果
        List<WarningTable> warningTables = new ArrayList<>();
        for (Hit<WarningTable> hit : response.hits().hits()) {
            warningTables.add(hit.source());
        }

        // 创建一个Map来存储统计结果，使用TreeMap来确保按时间排序
        Map<LocalDateTime, Long> warningsCountByHour = new TreeMap<>();

        // 遍历查询结果，统计每两个小时的预警数量
        for (WarningTable warningTable : warningTables) {
            LocalDateTime alertTime = LocalDateTime.parse(warningTable.getAlertTime(), formatter);
            LocalDateTime intervalKey = getTwoHourIntervalKey(alertTime);
            warningsCountByHour.put(intervalKey, warningsCountByHour.getOrDefault(intervalKey, 0L) + 1);
        }

        // 获取当天的每两个小时的时间列表
        List<LocalDateTime> twoHourIntervals = generateTwoHourIntervals(todayStart, todayEnd);

        // 将统计结果与时间列表合并，确保没有预警的时间段补0
        Map<String, Long> finalResult = twoHourIntervals.stream()
                .collect(Collectors.toMap(
                        interval -> interval.format(DateTimeFormatter.ofPattern("HH:mm")),  // 格式化时间为字符串
                        interval -> warningsCountByHour.getOrDefault(interval, 0L)
                ));

        // 创建一个Map来存储最终结果
        Map<String, Map<String, Long>> result = new HashMap<>();
        result.put("预警信息", finalResult);

        return result;
    }




    private WarningTable searchLatest() throws IOException {
        // 创建搜索请求
        SearchRequest request = SearchRequest.of(req -> req
                .index(esIndex)
                .size(1)
                .sort(s -> s.field(f -> f.field("alertTime").order(SortOrder.Desc)))
        );

        // 执行搜索请求
        SearchResponse<WarningTable> response = esClient.search(request, WarningTable.class);

        // 获取搜索结果
        List<Hit<WarningTable>> hits = response.hits().hits();
        if (!hits.isEmpty()) {
            Hit<WarningTable> hit = hits.get(0);
            WarningTable warningTable = hit.source();
            return warningTable;
        } else {
            return null;
        }
    }
    public String generateCameraId() throws IOException {
        WarningTable warningTable = searchLatest();
        SimpleDateFormat sdf = new SimpleDateFormat("MMdd");
        String datePart = sdf.format(new Date());
        String oldId="";
        if (warningTable == null){
            oldId=null;
        }else {
            oldId = warningTable.getAlertId();
        }

        if (oldId == null || oldId.isEmpty()) {
            return "JWD-"+datePart+"-000001";
        }
        int numericPart = Integer.parseInt(oldId.substring(9)) + 1;
        return String.format("JWD-%s-%06d", datePart, numericPart);
    }


    // 辅助方法：生成时间间隔的键
    private String getIntervalKey(LocalDateTime start, LocalDate date, int days) {
        long daysBetween = ChronoUnit.DAYS.between(start.toLocalDate(), date);
        int intervalIndex = (int) (daysBetween / days);
        LocalDateTime intervalStart = start.plusDays(intervalIndex * days);
        LocalDateTime intervalEnd = intervalStart.plusDays(days).minusSeconds(1);
        return intervalStart.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + " to " + intervalEnd.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }

    // 辅助方法：生成时间间隔列表
    private List<String> generateIntervals(LocalDateTime start, LocalDateTime end, int days) {
        List<String> intervals = new ArrayList<>();
        LocalDateTime current = start;
        while (current.isBefore(end)) {
            LocalDateTime intervalStart = current;
            LocalDateTime intervalEnd = current.plusDays(days).minusSeconds(1);
            intervals.add(intervalStart.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + " to " + intervalEnd.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            current = current.plusDays(days);
        }
        return intervals;
    }


    // 辅助方法：生成每两个小时的时间段键（使用LocalDateTime）
    private LocalDateTime getTwoHourIntervalKey(LocalDateTime alertTime) {
        int hour = alertTime.getHour();
        int intervalStartHour = (hour / 2) * 2;
        return alertTime.withHour(intervalStartHour).withMinute(0).withSecond(0).withNano(0);
    }

    // 辅助方法：生成当天的每两个小时的时间段列表（返回LocalDateTime）
    private List<LocalDateTime> generateTwoHourIntervals(LocalDateTime start, LocalDateTime end) {
        List<LocalDateTime> intervals = new ArrayList<>();
        LocalDateTime current = start;
        while (current.isBefore(end)) {
            intervals.add(current);
            current = current.plusHours(2);
        }
        return intervals;
    }


    @Override
    public boolean deleteWarngingTalbeByIds(List<String> ids) {
        List<WarningTable> tables = getTalbeList(ids);
        if (tables != null && !tables.isEmpty()) {
            boolean allDeleted = true;
            for (WarningTable table : tables) {
                // 1. 删除 MinIO 文件
                if (table.getCapturedImage() != null && !table.getCapturedImage().isEmpty()) {
                    boolean deleted = minioUtil.deleteFileByPath(table.getCapturedImage());
                    if (!deleted) {
                        logger.warn("删除 MinIO 文件失败: {}", table.getCapturedImage());
                    }
                }
                if (table.getCapturedVideo() != null && !table.getCapturedVideo().isEmpty()) {
                    boolean deleted = minioUtil.deleteFileByPath(table.getCapturedVideo());
                    if (!deleted) {
                        logger.warn("删除 MinIO 文件失败: {}", table.getCapturedVideo());
                    }
                }
                // 2. 删除 Elasticsearch 文档并检查结果
                try {
                    DeleteRequest deleteRequest = DeleteRequest.of(r -> r
                            .index(esIndex)  // 使用配置的索引名而不是硬编码
                            .id(table.getId())
                    );
                    DeleteResponse response = esClient.delete(deleteRequest);
                    // 检查删除是否成功
                    if (response.result() != Result.Deleted && response.result() != Result.NotFound) {
                        logger.warn("删除 Elasticsearch 文档可能失败，ID: {}, 结果: {}", table.getId(), response.result());
                        allDeleted = false;
                    }
                } catch (Exception e) {
                    logger.error("删除 Elasticsearch 文档失败，ID: {}", table.getId(), e);
                    allDeleted = false;
                }
            }
            return allDeleted;
        }
        return false;
    }

    // 当天统计
    @Override
    public Map<String, Long> countWarningsToday(Integer userId) {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);

        // 构建查询的时间范围
        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay(); // 次日零点
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        // 获取所有预警数据
        List<WarningTable> warnings = getWarningsInRange(
                userId,
                start.format(formatter),
                end.format(formatter)
        );

        // 准备分组结果
        Map<String, Long> result = generateTimeIntervals(2);

        // 按2小时时间区间分组计数
        for (WarningTable warning : warnings) {
            LocalDateTime alertTime = LocalDateTime.parse(warning.getAlertTime(), formatter);
            String intervalKey = getTwoHourIntervalEnd(alertTime);
            result.put(intervalKey, result.getOrDefault(intervalKey, 0L) + 1);
        }

        return result;

    }

    // 7天统计
    @Override
    public Map<String, Long> countWarningsLastSevenDays(Integer userId) {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);

        // 构建查询的时间范围
        LocalDateTime end = today.plusDays(1).atStartOfDay();
        LocalDateTime start = today.minusDays(6).atStartOfDay();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        // 获取所有预警数据
        List<WarningTable> warnings = getWarningsInRange(
                userId,
                start.format(formatter),
                end.format(formatter)
        );

        // 准备分组结果
        Map<String, Long> result = generateDateIntervals(7);

        // 按天分组计数
        for (WarningTable warning : warnings) {
            LocalDate alertDate = LocalDate.parse(warning.getAlertTime().substring(0, 10));
            String dayKey = alertDate.format(DateTimeFormatter.ofPattern("MM/dd日"));
            result.put(dayKey, result.getOrDefault(dayKey, 0L) + 1);
        }

        return result;
    }

    // 30天统计
    @Override
    public Map<String, Long> countWarningsLastMonth(Integer userId) {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);

        // 构建查询的时间范围
        LocalDate startDate = today.minusDays(30);
        LocalDateTime end = today.plusDays(1).atStartOfDay();
        LocalDateTime start = startDate.atStartOfDay();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        // 获取所有预警数据
        List<WarningTable> warnings = getWarningsInRange(
                userId,
                start.format(formatter),
                end.format(formatter)
        );

        // 准备分组结果
        Map<String, Long> result = generateThreeDayIntervals(30, 3);

        // 按3天一组分组计数
        for (WarningTable warning : warnings) {
            LocalDate alertDate = LocalDate.parse(warning.getAlertTime().substring(0, 10));
            String intervalKey = getThreeDayIntervalEnd(alertDate);
            result.put(intervalKey, result.getOrDefault(intervalKey, 0L) + 1);
        }

        return result;
    }

    @Override
    public Map<String, Long> getTopAlertMonthTypes(int limit, Integer userId) {
        try {
            // 计算时间范围：从当前时间往前推一个月
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime oneMonthAgo = now.minusMonths(1);
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

            // 构建查询条件：时间范围 + 可选的userId筛选
            BoolQuery.Builder boolQuery = QueryBuilders.bool();

            // 必选条件：时间范围在近一个月内
            boolQuery.must(QueryBuilders.range(r -> r
                    .field("alertTime")
                    .gte(JsonData.of(oneMonthAgo.format(formatter)))
                    .lte(JsonData.of(now.format(formatter)))
            ));

            // 可选条件：如果userId不为空，则添加用户筛选
            if (userId != null) {
                boolQuery.must(QueryBuilders.term(t -> t
                        .field("userId")
                        .value(userId)
                ));
            }

            // 构建聚合查询
            SearchRequest request = SearchRequest.of(s -> s
                    .index(esIndex)
                    .size(0) // 不需要返回实际文档
                    .query(boolQuery.build()._toQuery())
                    .aggregations("top_alert_types", a -> a
                            .terms(t -> t
                                    .field("alertType.keyword") // 使用keyword类型聚合
                                    .size(limit) // 获取前N名
                            )
                    )
            );

            // 执行查询
            SearchResponse<WarningTable> response = esClient.search(request, WarningTable.class);

            // 处理聚合结果
            if (response.aggregations() != null) {
                StringTermsAggregate agg = response.aggregations()
                        .get("top_alert_types")
                        .sterms();

                // 转换为Map<预警类型, 数量>
                Map<String, Long> result = new LinkedHashMap<>();
                for (StringTermsBucket bucket : agg.buckets().array()) {
                    String key = bucket.key().stringValue();
                    result.put(key, bucket.docCount());
                }
                return result;
            }

            return Collections.emptyMap();
        } catch (IOException e) {
            logger.error("查询预警类型排名失败", e);
            return Collections.emptyMap();
        }
    }



    @Override
    public List<Map<String, Object>> getTopAlertTypes(int limit, Integer userId) {
        try {
            // 构建查询条件：可选的userId筛选
            BoolQuery.Builder boolQuery = QueryBuilders.bool();

            // 如果userId不为空，则添加用户筛选条件
            if (userId != null) {
                boolQuery.must(QueryBuilders.term(t -> t
                        .field("userId")
                        .value(userId)
                ));
            }

            // 构建聚合查询
            SearchRequest request = SearchRequest.of(s -> s
                    .index(esIndex)
                    .size(0) // 不需要返回实际文档
                    .query(Query.of(q -> q.bool(boolQuery.build())))
                    .aggregations("top_alert_types", a -> a
                            .terms(t -> t
                                    .field("alertType.keyword") // 使用keyword类型聚合
                                    .size(limit) // 获取前N名
                            )
                    )
            );

            // 执行查询
            SearchResponse<WarningTable> response = esClient.search(request, WarningTable.class);

            // 处理聚合结果
            if (response.aggregations() != null) {
                StringTermsAggregate agg = response.aggregations()
                        .get("top_alert_types")
                        .sterms();

                return agg.buckets().array().stream()
                        .map(bucket -> {
                            // 使用LinkedHashMap保持插入顺序
                            Map<String, Object> item = new LinkedHashMap<>();
                            item.put("name", bucket.key().stringValue());
                            item.put("value", bucket.docCount());
                            return item;
                        })
                        .collect(Collectors.toList());
            }

            return Collections.emptyList();
        } catch (IOException e) {
            logger.error("查询预警类型排名失败", e);
            return Collections.emptyList();
        }
    }




    // 基础方法：获取时间范围内的预警记录
    private List<WarningTable> getWarningsInRange(Integer userId, String startTime, String endTime) {
        try {
            // 构建时间范围查询
            Query timeRangeQuery = RangeQuery.of(r -> r
                    .field("alertTime")
                    .gte(JsonData.of(startTime))
                    .lte(JsonData.of(endTime))
                    .timeZone(ZoneId.systemDefault().toString())
            )._toQuery();

            // 构建完整查询
            BoolQuery.Builder boolBuilder = new BoolQuery.Builder()
                    .must(timeRangeQuery);

            if (userId != null) {
                boolBuilder.must(TermQuery.of(t -> t
                        .field("userId")
                        .value(userId.toString())
                )._toQuery());
            }

            // 创建搜索请求（获取最多10000条记录）
            SearchRequest request = SearchRequest.of(s -> s
                    .index(esIndex)
                    .size(10000)
                    .query(q -> q.bool(boolBuilder.build()))
            );

            // 执行搜索
            SearchResponse<WarningTable> response = esClient.search(request, WarningTable.class);
            return response.hits().hits().stream()
                    .map(Hit::source)
                    .collect(Collectors.toList());
        } catch (IOException e) {
            logger.error("ES查询失败", e);
            return Collections.emptyList();
        }
    }

    // 工具方法：生成两小时时间区间（只返回结束小时）
    private Map<String, Long> generateTimeIntervals(int hoursInterval) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (int i = hoursInterval; i <= 24; i += hoursInterval) {
            int hour = i % 24;
            String endHour = String.format("%02d时", hour); // 添加"时"单位
            result.put(endHour, 0L);
        }
        return result;
    }

    // 工具方法：生成日期区间（返回月/日格式）
    private Map<String, Long> generateDateIntervals(int days) {
        Map<String, Long> result = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd日"); // 添加"日"单位

        for (int i = 0; i < days; i++) {
            LocalDate date = today.minusDays(i);
            result.put(date.format(formatter), 0L);
        }

        return result;
    }

    // 工具方法：生成3天区间（返回月/日格式）
    private Map<String, Long> generateThreeDayIntervals(int days, int interval) {
        Map<String, Long> result = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(days - 1);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd日"); // 添加"日"单位

        int groupCount = (int) Math.ceil((double) days / interval);

        for (int i = 0; i < groupCount; i++) {
            LocalDate intervalStart = start.plusDays(i * interval);
            LocalDate intervalEnd = intervalStart.plusDays(interval - 1);
            if (intervalEnd.isAfter(today)) {
                intervalEnd = today;
            }
            result.put(intervalEnd.format(formatter), 0L);
        }

        return result;
    }

    // 工具方法：确定2小时区间的结束小时
    private String getTwoHourIntervalEnd(LocalDateTime time) {
        int hour = time.getHour();
        int intervalStart = hour - (hour % 2);
        int intervalEndHour = (intervalStart + 2) % 24;
        return String.format("%02d时", intervalEndHour); // 添加"时"单位
    }

    // 工具方法：确定3天区间的结束日期
    private String getThreeDayIntervalEnd(LocalDate date) {
        // 计算区间起始日
        int dayOfMonth = date.getDayOfMonth();
        int intervalNumber = (dayOfMonth - 1) / 3;
        LocalDate intervalStart = date.withDayOfMonth(intervalNumber * 3 + 1);

        // 确定区间结束日
        LocalDate intervalEnd = intervalStart.plusDays(2);
        if (intervalEnd.isAfter(date.with(TemporalAdjusters.lastDayOfMonth()))) {
            intervalEnd = date.with(TemporalAdjusters.lastDayOfMonth());
        }

        return intervalEnd.format(DateTimeFormatter.ofPattern("MM/dd日")); // 添加"日"单位
    }


    // 工具方法：生成日期区间（只返回月日格式）
    private Map<String, Long> generateDateIntervals(int days, int interval) {
        Map<String, Long> result = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd");

        for (int i = 0; i < days; i++) {
            LocalDate date = today.minusDays(i);
            result.put(date.format(formatter), 0L);
        }

        return result;
    }


    // 工具方法：确定2小时区间
    private String getTwoHourInterval(LocalDateTime time) {
        int hour = time.getHour();
        int intervalStart = hour - (hour % 2);
        int intervalEnd = intervalStart + 2;
        return String.format("%02d:00-%02d:00", intervalStart, intervalEnd % 24);
    }

    // 工具方法：确定3天区间
    private String getThreeDayInterval(LocalDate date) {
        // 计算区间起始日（区间号 = (日期序号 - 1) / 3 的整数部分）
        int dayOfMonth = date.getDayOfMonth();
        int intervalNumber = (dayOfMonth - 1) / 3;
        LocalDate intervalStart = date.withDayOfMonth(intervalNumber * 3 + 1);

        // 确定区间结束日
        LocalDate intervalEnd = intervalStart.plusDays(2);
        // 处理月末的情况
        if (intervalEnd.isAfter(date.with(TemporalAdjusters.lastDayOfMonth()))) {
            intervalEnd = date.with(TemporalAdjusters.lastDayOfMonth());
        }

        return intervalStart.toString() + " to " + intervalEnd.toString();
    }



    public List<WarningTable> getTalbeList(List<String> ids) {
        List<Query> idQueries = ids.stream()
                .map(id -> Query.of(q -> q.term(t -> t.field("id").value(id))))
                .collect(Collectors.toList());

        SearchRequest request = SearchRequest.of(s -> s
                .index("warning_table")
                .query(q -> q
                        .bool(b -> b
                                .should(idQueries)
                                .minimumShouldMatch(String.valueOf(1))
                        )
                )
                .size(ids.size())
        );

        try {
            SearchResponse<WarningTable> response = esClient.search(request, WarningTable.class);
            return response.hits().hits().stream()
                    .map(Hit::source)
                    .collect(Collectors.toList());
        } catch (IOException e) {
            logger.error("查询 OCR 表失败", e);
            return Collections.emptyList();
        }
    }

}
